package in.pishon.shop.payment;

import in.pishon.shop.domain.Payment;
import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.domain.enums.PaymentStatus;
import in.pishon.shop.notify.NotificationService;
import in.pishon.shop.repo.ShopOrderRepository;
import in.pishon.shop.repo.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

@Service
public class PaymentEventService {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventService.class);

    private final ShopOrderRepository orders;
    private final PaymentRepository payments;
    private final NotificationService notifications;
    private final ObjectMapper mapper;

    public PaymentEventService(ShopOrderRepository orders, PaymentRepository payments,
                               NotificationService notifications, ObjectMapper mapper) {
        this.orders = orders;
        this.payments = payments;
        this.notifications = notifications;
        this.mapper = mapper;
    }

    /** Called only after the HMAC signature has been verified. Safe to call twice. */
    @Transactional
    public void applyVerified(String rawBody) {
        JsonNode root = mapper.readTree(rawBody);
        String type = root.path("type").asText();

        if (!"PAYMENT_SUCCESS_WEBHOOK".equals(type)) {
            log.info("Ignoring webhook of type {}", type);
            return;
        }

        JsonNode data = root.path("data");
        String orderRef = data.path("order").path("order_id").asText();
        String paymentId = data.path("payment").path("cf_payment_id").asText();

        if (payments.existsByGatewayPaymentId(paymentId)) {
            log.info("Payment {} already applied - ignoring retry", paymentId);
            return;
        }

        ShopOrder order = orders.findByOrderRef(orderRef)
                .orElseThrow(() -> new IllegalStateException("No order for " + orderRef));

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return;
        }

        // Cashfree reports rupees; we hold paise. Checked against our own record
        // rather than trusting the figure in the payload.
        BigDecimal paidRupees = new BigDecimal(data.path("payment").path("payment_amount").asText("0"));
        long paidPaise = paidRupees.movePointRight(2).longValueExact();

        Payment payment = payments.findByOrderId(order.getId()).stream().findFirst()
                .orElseGet(() -> {
                    Payment p = new Payment();
                    p.setOrder(order);
                    p.setMethod(order.getPaymentMethod());
                    p.setAmountPaise(order.getTotalPaise());
                    return payments.save(p);
                });

        payment.setGatewayPaymentId(paymentId);
        payment.setRawPayload(truncate(rawBody));

        if (paidPaise != order.getTotalPaise()) {
            log.error("Amount mismatch on {}: expected {} paise, webhook said {}",
                    orderRef, order.getTotalPaise(), paidPaise);
            order.setPaymentStatus(PaymentStatus.NEEDS_REVIEW);
            payment.setStatus(PaymentStatus.NEEDS_REVIEW);
            payment.setFailureReason("Amount mismatch: expected " + order.getTotalPaise()
                    + " paise, received " + paidPaise);
            return;
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        payment.setStatus(PaymentStatus.PAID);
        notifications.paymentReceived(order);

        log.info("Order {} marked PAID against payment {}", orderRef, paymentId);
    }

    private static String truncate(String s) {
        return s.length() <= 7900 ? s : s.substring(0, 7900);
    }
}
