package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Oil sells by pack size, so the variant - not the product - is what is bought. */
@Entity
@Table(name = "product_variant")
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(nullable = false)
    private int packSizeMl;

    /** All money is whole paise. Never floating point. */
    @Column(nullable = false)
    private long mrpPaise;

    @Column(nullable = false)
    private long salePricePaise;

    @Column(nullable = false)
    private int stockOnHand;

    /**
     * Held for orders that are placed but not yet paid or dispatched. Sellable
     * stock is stockOnHand minus this, which is what prevents overselling.
     */
    @Column(nullable = false)
    private int reservedQty = 0;

    @Column(nullable = false)
    private int lowStockThreshold = 5;

    /** Shipping is priced on weight, so the filled bottle weight matters. */
    @Column(nullable = false)
    private int grossWeightGrams = 0;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private Long version;

    public ProductVariant(String sku, int packSizeMl, long mrpPaise, long salePricePaise,
                          int stockOnHand, int grossWeightGrams) {
        this.sku = sku;
        this.packSizeMl = packSizeMl;
        this.mrpPaise = mrpPaise;
        this.salePricePaise = salePricePaise;
        this.stockOnHand = stockOnHand;
        this.grossWeightGrams = grossWeightGrams;
    }

    public int getSellableQty() {
        return Math.max(0, stockOnHand - reservedQty);
    }

    public boolean isLowStock() {
        return getSellableQty() <= lowStockThreshold;
    }

    public int getDiscountPercent() {
        if (mrpPaise <= 0 || salePricePaise >= mrpPaise) {
            return 0;
        }
        return (int) Math.round((mrpPaise - salePricePaise) * 100.0 / mrpPaise);
    }

    public void reserve(int qty) {
        if (qty > getSellableQty()) {
            throw new IllegalStateException("Not enough stock for " + sku
                    + ": asked " + qty + ", sellable " + getSellableQty());
        }
        reservedQty += qty;
    }

    /** Reservation becomes a real deduction once the parcel ships. */
    public void commitReservation(int qty) {
        reservedQty = Math.max(0, reservedQty - qty);
        stockOnHand = Math.max(0, stockOnHand - qty);
    }

    /** Cancelled before dispatch - the hold simply goes away. */
    public void releaseReservation(int qty) {
        reservedQty = Math.max(0, reservedQty - qty);
    }

    /** Returned after dispatch - the unit comes back to the shelf. */
    public void restock(int qty) {
        stockOnHand += qty;
    }
}
