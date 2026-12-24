package in.pishon.shop.payment;

import in.pishon.shop.domain.BusinessSettings;
import in.pishon.shop.domain.Coupon;
import org.springframework.stereotype.Service;

/**
 * The single place a payable amount is calculated. The browser sends variants
 * and quantities; every rupee is derived here from the database.
 */
@Service
public class PricingService {

    /** 5% on both HSN 3004 and 3305 since the September 2025 reform. */
    private static final long GST_BASIS_POINTS = 500;

    public Quote price(long subtotalPaise, Coupon coupon, BusinessSettings settings, boolean cod) {
        long discount = coupon == null ? 0 : coupon.discountFor(subtotalPaise);
        long afterDiscount = Math.max(0, subtotalPaise - discount);

        long shipping = afterDiscount >= settings.getFreeShippingAbovePaise()
                ? 0
                : settings.getFlatShippingPaise();

        long codFee = cod ? settings.getCodExtraFeePaise() : 0;

        // Indian MRP is inclusive of tax, so GST is extracted for the invoice
        // rather than added on top of the price the customer already sees.
        long netOfGst = Math.round(afterDiscount * 10000.0 / (10000 + GST_BASIS_POINTS));
        long gst = afterDiscount - netOfGst;

        long total = afterDiscount + shipping + codFee;

        return new Quote(subtotalPaise, discount, shipping, codFee, gst, total);
    }

    public record Quote(long subtotalPaise, long discountPaise, long shippingPaise,
                        long codFeePaise, long gstPaise, long totalPaise) {
    }
}
