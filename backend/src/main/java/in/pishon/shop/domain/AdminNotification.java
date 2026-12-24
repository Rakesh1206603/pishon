package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Persisted so an order placed while the dashboard is closed is still waiting
 * when the owner next logs in.
 */
@Entity
@Table(name = "admin_notification")
@Getter
@Setter
@NoArgsConstructor
public class AdminNotification {

    public enum Kind { NEW_ORDER, PAYMENT_RECEIVED, LOW_STOCK, UPI_VERIFICATION_PENDING, ORDER_CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Kind kind;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2000)
    private String body;

    /** Lets the dashboard open the order straight from the notification. */
    private Long orderId;
    private String orderRef;

    @Column(nullable = false)
    private boolean readFlag = false;

    @Column(nullable = false)
    private boolean emailSent = false;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public AdminNotification(Kind kind, String title, String body, Long orderId, String orderRef) {
        this.kind = kind;
        this.title = title;
        this.body = body;
        this.orderId = orderId;
        this.orderRef = orderRef;
    }
}
