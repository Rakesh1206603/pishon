package in.pishon.shop.payment;

import in.pishon.shop.config.PishonProperties;
import in.pishon.shop.domain.*;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import in.pishon.shop.notify.NotificationService;
import in.pishon.shop.repo.*;
import in.pishon.shop.security.AdminAuthService;
import in.pishon.shop.web.dto.CheckoutDtos.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ProductVariantRepository variants;
    private final ShopOrderRepository orders;
    private final CustomerRepository customers;
    private final CouponRepository coupons;
    private final PaymentRepository payments;
    private final OrderStatusHistoryRepository history;
    private final BusinessSettingsRepository settingsRepo;
    private final PricingService pricing;
    private final CashfreeProperties cashfreeProps;
    private final PishonProperties pishon;
    private final RestClient cashfree;
    private final NotificationService notifications;

    public CheckoutService(ProductVariantRepository variants, ShopOrderRepository orders,
                           CustomerRepository customers, CouponRepository coupons,
                           PaymentRepository payments, OrderStatusHistoryRepository history,
                           BusinessSettingsRepository settingsRepo, PricingService pricing,
                           CashfreeProperties cashfreeProps, PishonProperties pishon,
                           RestClient cashfree, NotificationService notifications) {
        this.variants = variants;
        this.orders = orders;
        this.customers = customers;
        this.coupons = coupons;
        this.payments = payments;
        this.history = history;
        this.settingsRepo = settingsRepo;
        this.pricing = pricing;
        this.cashfreeProps = cashfreeProps;
        this.pishon = pishon;
        this.cashfree = cashfree;
        this.notifications = notifications;
    }

    @Transactional
    public OrderSummary placeOrder(PlaceOrderRequest req) {
        // A refresh replays the same key. Return the original order, do not duplicate.
        var existing = orders.findByIdempotencyKey(req.idempotencyKey());
        if (existing.isPresent()) {
            log.info("Idempotency key replayed - returning existing order {}", existing.get().getOrderRef());
            return summarise(existing.get(), null, null, true);
        }

        BusinessSettings settings = settingsRepo.findById(1L).orElseThrow();
        assertMethodEnabled(req.paymentMethod(), settings);

        ShopOrder order = new ShopOrder();
        order.setOrderRef(generateOrderRef());
        order.setTrackingToken(AdminAuthService.randomToken());
        order.setIdempotencyKey(req.idempotencyKey());
        order.setPaymentMethod(req.paymentMethod());
        order.setAddress(toAddress(req.address()));

        long subtotal = 0;
        for (CartLine line : req.items()) {
            // Locked read: two simultaneous checkouts must not both take the last unit.
            ProductVariant variant = variants.findByIdForUpdate(line.variantId())
                    .orElseThrow(() -> new IllegalArgumentException("Unknown product variant"));

            if (!variant.isActive() || !variant.getProduct().isVisibleToCustomers()) {
                throw new IllegalStateException("That product is not available");
            }
            variant.reserve(line.quantity());

            String image = variant.getProduct().getImages().isEmpty()
                    ? null
                    : variant.getProduct().getImages().get(0).getUrl();

            OrderItem item = new OrderItem(variant, line.quantity(), image);
            order.addItem(item);
            subtotal += item.getLineTotalPaise();
        }
        order.setStockReserved(true);

        Coupon coupon = resolveCoupon(req.couponCode(), subtotal);
        boolean cod = req.paymentMethod() == PaymentMethod.COD;
        PricingService.Quote quote = pricing.price(subtotal, coupon, settings, cod);

        order.setSubtotalPaise(quote.subtotalPaise());
        order.setDiscountPaise(quote.discountPaise());
        order.setShippingPaise(quote.shippingPaise() + quote.codFeePaise());
        order.setGstPaise(quote.gstPaise());
        order.setTotalPaise(quote.totalPaise());
        if (coupon != null) {
            order.setCouponCode(coupon.getCode());
            coupon.setUsedCount(coupon.getUsedCount() + 1);
        }

        order.setCustomer(findOrCreateCustomer(req.address()));
        order.setPaymentStatus(cod ? PaymentStatus.PENDING : PaymentStatus.PENDING);
        orders.save(order);

        history.save(new OrderStatusHistory(order, null, FulfilmentStatus.NEW_ORDER,
                "Order placed", "system"));

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(req.paymentMethod());
        payment.setAmountPaise(order.getTotalPaise());
        payment.setStatus(PaymentStatus.PENDING);
        payments.save(payment);

        notifications.newOrder(order);

        return switch (req.paymentMethod()) {
            case COD -> summarise(order, null, null, false);
            case UPI_MANUAL -> summarise(order, null, buildUpiLink(order, settings), false);
            case CASHFREE -> summarise(order, startCashfreeSession(order, payment), null, false);
        };
    }

    private void assertMethodEnabled(PaymentMethod method, BusinessSettings s) {
        boolean enabled = switch (method) {
            case COD -> s.isCodEnabled();
            case UPI_MANUAL -> s.isUpiManualEnabled();
            case CASHFREE -> s.isCashfreeEnabled() && cashfreeProps.isConfigured();
        };
        if (!enabled) {
            throw new IllegalStateException("That payment method is not available right now");
        }
    }

    /**
     * Asks Cashfree directly what happened to an order, and applies the answer.
     *
     * <p>Webhooks can be delayed, mis-configured or lost, and a customer whose
     * money has left their account should not be stranded because of it. This
     * is a second, independent confirmation path: the server asks Cashfree
     * using its own credentials, so nothing the browser sends is trusted. The
     * amount is still re-checked against our own record before anything is
     * marked paid.
     *
     * <p>Authorised by the order's private tracking token.
     */
    @Transactional
    public String reconcileWithGateway(String trackingToken) {
        ShopOrder order = orders.findByTrackingToken(trackingToken)
                .orElseThrow(() -> new IllegalArgumentException("Unknown order"));

        if (order.getPaymentMethod() != PaymentMethod.CASHFREE
                || order.getPaymentStatus() == PaymentStatus.PAID
                || !cashfreeProps.isConfigured()) {
            return order.getPaymentStatus().name();
        }

        CashfreeOrderStatus status;
        try {
            status = cashfree.get()
                    .uri("/orders/{ref}", order.getOrderRef())
                    .retrieve()
                    .body(CashfreeOrderStatus.class);
        } catch (Exception e) {
            log.warn("Could not reconcile {} with Cashfree: {}", order.getOrderRef(), e.getMessage());
            return order.getPaymentStatus().name();
        }

        if (status == null || status.orderStatus() == null) {
            return order.getPaymentStatus().name();
        }

        switch (status.orderStatus()) {
            case "PAID" -> {
                long paidPaise = status.orderAmount() == null ? -1
                        : status.orderAmount().movePointRight(2).longValueExact();

                if (paidPaise != order.getTotalPaise()) {
                    log.error("Amount mismatch reconciling {}: expected {}, gateway says {}",
                            order.getOrderRef(), order.getTotalPaise(), paidPaise);
                    order.setPaymentStatus(PaymentStatus.NEEDS_REVIEW);
                    break;
                }
                order.setPaymentStatus(PaymentStatus.PAID);
                payments.findByOrderId(order.getId()).stream().findFirst()
                        .ifPresent(p -> p.setStatus(PaymentStatus.PAID));
                notifications.paymentReceived(order);
                log.info("Order {} marked PAID by gateway reconciliation", order.getOrderRef());
            }
            case "EXPIRED", "TERMINATED" -> order.setPaymentStatus(PaymentStatus.FAILED);
            default -> { /* ACTIVE: customer has not finished paying yet */ }
        }

        return order.getPaymentStatus().name();
    }

    /** Customer claims a UPI payment. This records evidence; it does NOT mark paid. */
    @Transactional
    public void submitUtr(UtrSubmission submission) {
        ShopOrder order = orders.findByOrderRef(submission.orderRef())
                .orElseThrow(() -> new IllegalArgumentException("Unknown order"));

        if (order.getPaymentMethod() != PaymentMethod.UPI_MANUAL) {
            throw new IllegalStateException("This order was not placed by direct UPI");
        }

        Payment payment = payments.findByOrderId(order.getId()).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No payment row for order"));

        payment.setClaimedUtr(submission.utr());
        payment.setStatus(PaymentStatus.AWAITING_VERIFICATION);
        order.setPaymentStatus(PaymentStatus.AWAITING_VERIFICATION);

        notifications.upiVerificationPending(order, submission.utr());
        log.info("UTR recorded for {} - awaiting manual verification", order.getOrderRef());
    }

    private String startCashfreeSession(ShopOrder order, Payment payment) {
        Map<String, Object> customer = new LinkedHashMap<>();
        customer.put("customer_id", "cust_" + order.getId());
        customer.put("customer_name", order.getAddress().getFullName());
        customer.put("customer_email",
                order.getAddress().getEmail() == null ? "noreply@pishon.in" : order.getAddress().getEmail());
        customer.put("customer_phone", order.getAddress().getMobile());

        Map<String, Object> meta = new LinkedHashMap<>();
        // Carries the tracking token so the processing page can poll the order
        // without exposing anything the customer does not already hold.
        meta.put("return_url", pishon.getAppBaseUrl() + "/order/processing?t=" + order.getTrackingToken());
        meta.put("notify_url", pishon.getApiBaseUrl() + "/api/payments/cashfree/webhook");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("order_id", order.getOrderRef());
        // Razorpay speaks paise; Cashfree speaks rupees. Converted once, here.
        body.put("order_amount", BigDecimal.valueOf(order.getTotalPaise()).movePointLeft(2));
        body.put("order_currency", "INR");
        body.put("customer_details", customer);
        body.put("order_meta", meta);

        CashfreeOrderResponse res = cashfree.post().uri("/orders").body(body)
                .retrieve().body(CashfreeOrderResponse.class);

        if (res == null || res.paymentSessionId() == null) {
            throw new IllegalStateException("Cashfree returned no payment session");
        }
        payment.setGatewayOrderId(res.orderId());
        return res.paymentSessionId();
    }

    private String buildUpiLink(ShopOrder order, BusinessSettings settings) {
        String amount = BigDecimal.valueOf(order.getTotalPaise()).movePointLeft(2).toPlainString();
        return "upi://pay?pa=" + enc(pishon.getMerchantVpa())
                + "&pn=" + enc(settings.getBrandName())
                + "&am=" + amount
                + "&tn=" + enc(order.getOrderRef())
                + "&cu=INR";
    }

    private Coupon resolveCoupon(String code, long subtotal) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return coupons.findByCodeIgnoreCase(code.trim())
                .filter(c -> c.isUsableNow(subtotal))
                .orElse(null);
    }

    private Customer findOrCreateCustomer(AddressInput a) {
        return customers.findByMobile(a.mobile()).orElseGet(() -> {
            Customer c = new Customer();
            c.setFullName(a.fullName());
            c.setMobile(a.mobile());
            c.setEmail(a.email());
            return customers.save(c);
        });
    }

    private DeliveryAddress toAddress(AddressInput a) {
        DeliveryAddress d = new DeliveryAddress();
        d.setFullName(a.fullName());
        d.setMobile(a.mobile());
        d.setAltMobile(blankToNull(a.altMobile()));
        d.setEmail(blankToNull(a.email()));
        d.setHouseNo(a.houseNo());
        d.setBuilding(blankToNull(a.building()));
        d.setStreet(a.street());
        d.setArea(a.area());
        d.setLandmark(blankToNull(a.landmark()));
        d.setCity(a.city());
        d.setDistrict(a.district());
        d.setState(a.state());
        d.setPincode(a.pincode());
        d.setDeliveryInstructions(blankToNull(a.deliveryInstructions()));
        return d;
    }

    private OrderSummary summarise(ShopOrder o, String sessionId, String upiLink, boolean duplicate) {
        return new OrderSummary(o.getOrderRef(), o.getTrackingToken(), o.getSubtotalPaise(),
                o.getDiscountPaise(), o.getShippingPaise(), o.getGstPaise(), o.getTotalPaise(),
                o.getPaymentMethod().name(), o.getPaymentStatus().name(),
                o.getFulfilmentStatus().name(), sessionId, upiLink, duplicate);
    }

    private String generateOrderRef() {
        String day = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String suffix = String.format("%04d", RANDOM.nextInt(10000));
        return "PSH-" + day + "-" + suffix;
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v;
    }

    private static String enc(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public record CashfreeOrderResponse(
            @com.fasterxml.jackson.annotation.JsonProperty("order_id") String orderId,
            @com.fasterxml.jackson.annotation.JsonProperty("payment_session_id") String paymentSessionId,
            @com.fasterxml.jackson.annotation.JsonProperty("order_status") String orderStatus) {
    }

    /** Cashfree's view of an order, used by {@link #reconcileWithGateway}. */
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record CashfreeOrderStatus(
            @com.fasterxml.jackson.annotation.JsonProperty("order_id") String orderId,
            @com.fasterxml.jackson.annotation.JsonProperty("order_status") String orderStatus,
            @com.fasterxml.jackson.annotation.JsonProperty("order_amount") BigDecimal orderAmount) {
    }
}
