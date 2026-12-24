package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "coupon")
@Getter
@Setter
@NoArgsConstructor
public class Coupon {

    public enum DiscountType { PERCENT, FLAT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType discountType = DiscountType.PERCENT;

    /** Percent points when PERCENT, paise when FLAT. "value" is reserved in SQL. */
    @Column(name = "discount_value", nullable = false)
    private long value;

    @Column(nullable = false)
    private long minOrderPaise = 0;

    /** Caps a percentage discount. Zero means uncapped. */
    @Column(nullable = false)
    private long maxDiscountPaise = 0;

    @Column(nullable = false)
    private int usageLimit = 0;   // 0 = unlimited

    @Column(nullable = false)
    private int usedCount = 0;

    private Instant validFrom;
    private Instant validTo;

    @Column(nullable = false)
    private boolean active = true;

    public boolean isUsableNow(long subtotalPaise) {
        Instant now = Instant.now();
        if (!active) return false;
        if (subtotalPaise < minOrderPaise) return false;
        if (usageLimit > 0 && usedCount >= usageLimit) return false;
        if (validFrom != null && now.isBefore(validFrom)) return false;
        if (validTo != null && now.isAfter(validTo)) return false;
        return true;
    }

    public long discountFor(long subtotalPaise) {
        if (!isUsableNow(subtotalPaise)) {
            return 0;
        }
        long discount = discountType == DiscountType.PERCENT
                ? Math.round(subtotalPaise * value / 100.0)
                : value;
        if (maxDiscountPaise > 0) {
            discount = Math.min(discount, maxDiscountPaise);
        }
        return Math.min(discount, subtotalPaise);
    }
}
