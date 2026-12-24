package in.pishon.shop.domain;

import in.pishon.shop.domain.enums.FulfilmentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Append-only audit trail. Rows are never updated or deleted. */
@Entity
@Table(name = "order_status_history")
@Getter
@Setter
@NoArgsConstructor
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private ShopOrder order;

    @Enumerated(EnumType.STRING)
    private FulfilmentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FulfilmentStatus toStatus;

    @Column(length = 1000)
    private String note;

    /** Admin email, or "system" for automatic transitions. */
    @Column(nullable = false)
    private String changedBy;

    /** Only entries marked visible appear on the customer tracking page. */
    @Column(nullable = false)
    private boolean customerVisible = true;

    @Column(nullable = false)
    private Instant changedAt = Instant.now();

    public OrderStatusHistory(ShopOrder order, FulfilmentStatus from, FulfilmentStatus to,
                              String note, String changedBy) {
        this.order = order;
        this.fromStatus = from;
        this.toStatus = to;
        this.note = note;
        this.changedBy = changedBy;
    }
}
