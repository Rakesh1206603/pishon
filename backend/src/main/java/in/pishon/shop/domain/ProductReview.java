package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A review can only be written against a real, delivered order, identified by
 * that order's private tracking token. There is no open submission form, so
 * the shop cannot accumulate invented praise - every row here is a purchase
 * that actually happened.
 */
@Entity
@Table(name = "product_review",
       uniqueConstraints = @UniqueConstraint(name = "uk_review_per_order",
                                             columnNames = {"order_id", "product_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ProductReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    /** One review per order per product, enforced by the unique constraint. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private ShopOrder order;

    /** First name only. The full name is never shown publicly. */
    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    private int rating;

    private String title;

    @Column(length = 2000)
    private String body;

    /**
     * Nothing appears on the shop until the owner approves it. This is a
     * moderation gate, not a filter for bad ratings - see the admin screen.
     */
    @Column(nullable = false)
    private boolean approved = false;

    private String moderatedBy;
    private Instant moderatedAt;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public ProductReview(Product product, ShopOrder order, String displayName,
                         int rating, String title, String body) {
        this.product = product;
        this.order = order;
        this.displayName = displayName;
        this.rating = rating;
        this.title = title;
        this.body = body;
    }
}
