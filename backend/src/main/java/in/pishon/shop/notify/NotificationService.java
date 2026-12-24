package in.pishon.shop.notify;

import in.pishon.shop.config.PishonProperties;
import in.pishon.shop.domain.AdminNotification;
import in.pishon.shop.domain.AdminNotification.Kind;
import in.pishon.shop.domain.BusinessSettings;
import in.pishon.shop.domain.ProductVariant;
import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.repo.AdminNotificationRepository;
import in.pishon.shop.repo.BusinessSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Notifications are written to the database first. Email, push and WhatsApp are
 * optional delivery channels layered on top, so an order is never lost because
 * an external service was unavailable or unconfigured.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a").withZone(ZoneId.of("Asia/Kolkata"));

    private final AdminNotificationRepository repo;
    private final EmailService email;
    private final BusinessSettingsRepository settingsRepo;
    private final PishonProperties pishon;

    public NotificationService(AdminNotificationRepository repo, EmailService email,
                               BusinessSettingsRepository settingsRepo, PishonProperties pishon) {
        this.repo = repo;
        this.email = email;
        this.settingsRepo = settingsRepo;
        this.pishon = pishon;
    }

    @Transactional
    public void newOrder(ShopOrder order) {
        String body = """
                Order    : %s
                Customer : %s
                Mobile   : %s
                Items    : %s
                Total    : Rs %s
                Payment  : %s (%s)
                Address  :
                %s
                Placed   : %s
                """.formatted(
                order.getOrderRef(),
                order.getAddress().getFullName(),
                order.getAddress().getMobile(),
                describeItems(order),
                rupees(order.getTotalPaise()),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getAddress().asLabelBlock(),
                STAMP.format(order.getPlacedAt()));

        repo.save(new AdminNotification(Kind.NEW_ORDER,
                "New order " + order.getOrderRef() + " - Rs " + rupees(order.getTotalPaise()),
                body, order.getId(), order.getOrderRef()));

        log.info("Notification stored for new order {}", order.getOrderRef());

        email.toOwner("New order " + order.getOrderRef() + " - Rs " + rupees(order.getTotalPaise()),
                EmailTemplates.ownerNewOrder(order));

        emailCustomer(order, "Your order is confirmed",
                s -> EmailTemplates.customerOrderPlaced(order, s, trackUrl(order)));
    }

    @Transactional
    public void orderShipped(ShopOrder order, String courier, String awb) {
        emailCustomer(order, "Your parcel is on its way",
                s -> EmailTemplates.customerShipped(order, courier, awb, trackUrl(order)));
    }

    @Transactional
    public void orderDelivered(ShopOrder order) {
        emailCustomer(order, "Your order has been delivered",
                s -> EmailTemplates.customerDelivered(order));
    }

    @Transactional
    public void orderCancelled(ShopOrder order, String reason) {
        emailCustomer(order, "Your order has been cancelled",
                s -> EmailTemplates.customerCancelled(order, reason));
    }

    /**
     * Customer email is optional at checkout, so this quietly does nothing when
     * the buyer did not give one.
     */
    private void emailCustomer(ShopOrder order, String subject,
                               java.util.function.Function<BusinessSettings, String> template) {
        String to = order.getAddress().getEmail();
        if (to == null || to.isBlank()) {
            return;
        }
        BusinessSettings s = settingsRepo.findById(1L).orElse(null);
        if (s == null) {
            return;
        }
        email.send(to, order.getAddress().getFullName(), subject, template.apply(s));
    }

    private String trackUrl(ShopOrder order) {
        return pishon.getAppBaseUrl() + "/track/" + order.getTrackingToken();
    }

    /**
     * Click-to-chat link. Free, unlike the WhatsApp Business API, but it opens
     * a prefilled message for the owner to send by hand.
     */
    public String whatsappLinkFor(ShopOrder order) {
        String text = "Hello " + order.getAddress().getFullName()
                + ", this is about your Pishon order " + order.getOrderRef()
                + " for Rs " + rupees(order.getTotalPaise()) + ".";
        return "https://wa.me/91" + order.getAddress().getMobile()
                + "?text=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    @Transactional
    public void upiVerificationPending(ShopOrder order, String utr) {
        repo.save(new AdminNotification(Kind.UPI_VERIFICATION_PENDING,
                "UPI payment to verify - " + order.getOrderRef(),
                "Customer submitted UTR " + utr + " for Rs " + rupees(order.getTotalPaise())
                        + ". Check this against your bank statement before dispatching.",
                order.getId(), order.getOrderRef()));

        email.toOwner("UPI payment to verify - " + order.getOrderRef(),
                EmailTemplates.ownerUpiToVerify(order, utr));
    }

    @Transactional
    public void paymentReceived(ShopOrder order) {
        repo.save(new AdminNotification(Kind.PAYMENT_RECEIVED,
                "Payment received - " + order.getOrderRef(),
                "Rs " + rupees(order.getTotalPaise()) + " confirmed for " + order.getOrderRef(),
                order.getId(), order.getOrderRef()));
    }

    @Transactional
    public void lowStock(ProductVariant variant) {
        repo.save(new AdminNotification(Kind.LOW_STOCK,
                "Low stock - " + variant.getSku(),
                variant.getSku() + " has only " + variant.getSellableQty() + " left to sell.",
                null, null));
    }

    private String describeItems(ShopOrder order) {
        return order.getItems().stream()
                .map(i -> i.getQuantity() + " x " + i.getProductName() + " (" + i.getPackSizeMl() + " ml)")
                .reduce((a, b) -> a + ", " + b)
                .orElse("-");
    }

    private static String rupees(long paise) {
        return BigDecimal.valueOf(paise).movePointLeft(2).toPlainString();
    }
}
