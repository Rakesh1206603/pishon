package in.pishon.shop.domain;

import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "payment")
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private ShopOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(nullable = false)
    private long amountPaise;

    private String gatewayOrderId;

    /** Unique, so a replayed webhook cannot be applied twice. */
    @Column(unique = true)
    private String gatewayPaymentId;

    /** UPI reference the customer types in. Evidence to check, not proof of payment. */
    private String claimedUtr;

    /** Who signed off the manual UPI check, and when. Never auto-filled. */
    private String verifiedByAdmin;
    private Instant verifiedAt;

    @Column(length = 8000)
    private String rawPayload;

    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
