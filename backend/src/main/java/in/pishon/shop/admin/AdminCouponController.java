package in.pishon.shop.admin;

import in.pishon.shop.domain.Coupon;
import in.pishon.shop.domain.Coupon.DiscountType;
import in.pishon.shop.repo.CouponRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

/** Owner-only. Enforced in SecurityConfig by path. */
@RestController
@RequestMapping("/api/admin/coupons")
public class AdminCouponController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final CouponRepository coupons;

    public AdminCouponController(CouponRepository coupons) {
        this.coupons = coupons;
    }

    @GetMapping
    public List<CouponView> list() {
        return coupons.findAll().stream()
                .sorted(Comparator.comparing(Coupon::getId).reversed())
                .map(CouponView::of)
                .toList();
    }

    @PostMapping
    @Transactional
    public CouponView create(@Valid @RequestBody CouponInput in) {
        String code = in.code().trim().toUpperCase();

        if (coupons.findByCodeIgnoreCase(code).isPresent()) {
            throw new IllegalStateException("A coupon with code " + code + " already exists");
        }
        validate(in);

        Coupon c = new Coupon();
        c.setCode(code);
        apply(c, in);
        return CouponView.of(coupons.save(c));
    }

    @PutMapping("/{id}")
    @Transactional
    public CouponView update(@PathVariable Long id, @Valid @RequestBody CouponInput in) {
        validate(in);
        Coupon c = coupons.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Coupon not found"));
        // The code itself is not editable: changing it would silently break any
        // link or poster already carrying the old one.
        apply(c, in);
        return CouponView.of(c);
    }

    @PostMapping("/{id}/active")
    @Transactional
    public CouponView setActive(@PathVariable Long id, @RequestBody ActiveInput in) {
        Coupon c = coupons.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Coupon not found"));
        c.setActive(in.active());
        return CouponView.of(c);
    }

    /** Deletable only while unused, so a past order's discount stays explainable. */
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Coupon c = coupons.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Coupon not found"));

        if (c.getUsedCount() > 0) {
            throw new IllegalStateException(
                    "This coupon has been used " + c.getUsedCount() + " time(s) and cannot be deleted. "
                            + "Deactivate it instead.");
        }
        coupons.delete(c);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------

    private void validate(CouponInput in) {
        if (in.discountType() == DiscountType.PERCENT && in.value() > 100) {
            throw new IllegalStateException("A percentage discount cannot be more than 100%");
        }
        if (in.validFrom() != null && in.validTo() != null
                && in.validFrom().isAfter(in.validTo())) {
            throw new IllegalStateException("The start date cannot be after the end date");
        }
    }

    private void apply(Coupon c, CouponInput in) {
        c.setDiscountType(in.discountType());
        // Percent is stored as points, flat as paise. The UI sends rupees for
        // flat discounts, so convert once here.
        c.setValue(in.discountType() == DiscountType.PERCENT ? in.value() : in.value() * 100);
        c.setMinOrderPaise(in.minOrderRupees() * 100);
        c.setMaxDiscountPaise(in.maxDiscountRupees() * 100);
        c.setUsageLimit(in.usageLimit());
        c.setActive(in.active());
        c.setValidFrom(toInstant(in.validFrom(), false));
        c.setValidTo(toInstant(in.validTo(), true));
    }

    private static Instant toInstant(LocalDate date, boolean endOfDay) {
        if (date == null) {
            return null;
        }
        return endOfDay
                ? date.plusDays(1).atStartOfDay(IST).toInstant().minusSeconds(1)
                : date.atStartOfDay(IST).toInstant();
    }

    public record CouponInput(
            @NotBlank String code,
            DiscountType discountType,
            /** Percentage points, or rupees when the type is FLAT. */
            @Min(0) long value,
            @Min(0) long minOrderRupees,
            /** Caps a percentage discount. Zero means uncapped. */
            @Min(0) long maxDiscountRupees,
            @Min(0) int usageLimit,
            LocalDate validFrom,
            LocalDate validTo,
            boolean active) {
    }

    public record ActiveInput(boolean active) {
    }

    public record CouponView(Long id, String code, String discountType, long value,
                             long minOrderPaise, long maxDiscountPaise,
                             int usageLimit, int usedCount,
                             String validFrom, String validTo,
                             boolean active, boolean usable, String summary) {

        static CouponView of(Coupon c) {
            return new CouponView(c.getId(), c.getCode(), c.getDiscountType().name(), c.getValue(),
                    c.getMinOrderPaise(), c.getMaxDiscountPaise(),
                    c.getUsageLimit(), c.getUsedCount(),
                    c.getValidFrom() == null ? null : c.getValidFrom().atZone(IST).toLocalDate().toString(),
                    c.getValidTo() == null ? null : c.getValidTo().atZone(IST).toLocalDate().toString(),
                    c.isActive(), c.isUsableNow(Long.MAX_VALUE / 4), describe(c));
        }

        private static String describe(Coupon c) {
            StringBuilder sb = new StringBuilder();
            if (c.getDiscountType() == DiscountType.PERCENT) {
                sb.append(c.getValue()).append("% off");
                if (c.getMaxDiscountPaise() > 0) {
                    sb.append(", up to ₹").append(c.getMaxDiscountPaise() / 100);
                }
            } else {
                sb.append("₹").append(c.getValue() / 100).append(" off");
            }
            if (c.getMinOrderPaise() > 0) {
                sb.append(" on orders over ₹").append(c.getMinOrderPaise() / 100);
            }
            return sb.toString();
        }
    }
}
