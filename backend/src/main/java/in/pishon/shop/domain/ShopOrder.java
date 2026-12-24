package in.pishon.shop.domain;

import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shop_order", indexes = {
        @Index(name = "idx_order_ref", columnList = "orderRef"),
        @Index(name = "idx_order_tracking", columnList = "trackingToken")
})
@Getter
@Setter
@NoArgsConstructor
public class ShopOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Human-facing, e.g. PSH-26122-0007. Shown to the customer and on the label. */
    @Column(nullable = false, unique = true)
    private String orderRef;

    /**
     * Unguessable token for the tracking link. The order ref alone must never
     * be enough to read someone else's address.
     */
    @Column(nullable = false, unique = true, length = 64)
    private String trackingToken;

    /**
     * Supplied by the browser at checkout. A refresh replays the same key and
     * returns the original order rather than creating a second one.
     */
    @Column(unique = true, length = 80)
    private String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @OneToOne(cascade = CascadeType.ALL, optional = false)
    @JoinColumn(name = "address_id")
    private DeliveryAddress address;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false) private long subtotalPaise;
    @Column(nullable = false) private long discountPaise;
    @Column(nullable = false) private long shippingPaise;
    /** GST component contained within the inclusive price, for the invoice only. */
    @Column(nullable = false) private long gstPaise;
    @Column(nullable = false) private long totalPaise;

    private String couponCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod = PaymentMethod.COD;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FulfilmentStatus fulfilmentStatus = FulfilmentStatus.NEW_ORDER;

    @Column(length = 2000)
    private String adminNotes;

    @Column(nullable = false)
    private Instant placedAt = Instant.now();

    /** True once stock has been reserved, so cancellation knows what to release. */
    @Column(nullable = false)
    private boolean stockReserved = false;

    @Column(nullable = false)
    private boolean stockCommitted = false;

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
    }

    public int totalUnits() {
        return items.stream().mapToInt(OrderItem::getQuantity).sum();
    }

    /** COD amount the courier must collect. Zero for anything already paid. */
    public long codAmountPaise() {
        return paymentMethod == PaymentMethod.COD && paymentStatus != PaymentStatus.PAID
                ? totalPaise
                : 0;
    }
}
