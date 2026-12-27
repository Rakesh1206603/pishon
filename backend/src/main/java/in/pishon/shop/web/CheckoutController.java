package in.pishon.shop.web;

import in.pishon.shop.domain.Coupon;
import in.pishon.shop.payment.CheckoutService;
import in.pishon.shop.repo.CouponRepository;
import in.pishon.shop.web.dto.CheckoutDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class CheckoutController {

    private final CheckoutService checkout;
    private final CouponRepository coupons;

    public CheckoutController(CheckoutService checkout, CouponRepository coupons) {
        this.checkout = checkout;
        this.coupons = coupons;
    }

    /** Guest checkout. No account required. */
    @PostMapping("/api/checkout/place-order")
    public OrderSummary placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return checkout.placeOrder(request);
    }

    /** Records the customer's claimed UTR. Does not mark anything paid. */
    @PostMapping("/api/checkout/submit-utr")
    public ResponseEntity<Void> submitUtr(@Valid @RequestBody UtrSubmission submission) {
        checkout.submitUtr(submission);
        return ResponseEntity.accepted().build();
    }

    /**
     * Second confirmation path for a gateway payment, used by the processing
     * page. The server asks Cashfree itself, so a customer cannot assert that
     * they paid. Authorised by the order's private tracking token.
     */
    @PostMapping("/api/checkout/reconcile/{trackingToken}")
    public Map<String, String> reconcile(@PathVariable String trackingToken) {
        return Map.of("paymentStatus", checkout.reconcileWithGateway(trackingToken));
    }

    @PostMapping("/api/coupons/validate")
    public CouponCheckResponse validateCoupon(@Valid @RequestBody CouponCheckRequest request) {
        Coupon coupon = coupons.findByCodeIgnoreCase(request.code().trim()).orElse(null);

        if (coupon == null) {
            return new CouponCheckResponse(false, "That coupon code was not recognised", 0);
        }
        if (!coupon.isUsableNow(request.subtotalPaise())) {
            return new CouponCheckResponse(false, "That coupon cannot be used on this order", 0);
        }
        return new CouponCheckResponse(true, "Coupon applied", coupon.discountFor(request.subtotalPaise()));
    }
}
