package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Names and prices are snapshotted. Renaming a product or changing its price
 * must never rewrite what a past customer actually bought and paid.
 */
@Entity
@Table(name = "order_item")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private ShopOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    @Column(nullable = false) private String productName;
    @Column(nullable = false) private String sku;
    @Column(nullable = false) private int packSizeMl;
    private String imageUrl;

    @Column(nullable = false) private int quantity;
    @Column(nullable = false) private long unitPricePaise;
    @Column(nullable = false) private long mrpPaise;
    @Column(nullable = false) private long lineTotalPaise;

    public OrderItem(ProductVariant variant, int quantity, String imageUrl) {
        this.variant = variant;
        this.productName = variant.getProduct().getName();
        this.sku = variant.getSku();
        this.packSizeMl = variant.getPackSizeMl();
        this.imageUrl = imageUrl;
        this.quantity = quantity;
        this.unitPricePaise = variant.getSalePricePaise();
        this.mrpPaise = variant.getMrpPaise();
        this.lineTotalPaise = variant.getSalePricePaise() * quantity;
    }
}
