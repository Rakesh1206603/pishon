package in.pishon.shop.web;

import in.pishon.shop.domain.OrderItem;
import in.pishon.shop.domain.Product;
import in.pishon.shop.domain.ProductReview;
import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.repo.ProductRepository;
import in.pishon.shop.repo.ProductReviewRepository;
import in.pishon.shop.repo.ShopOrderRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

/**
 * Public review endpoints.
 *
 * <p>Writing one requires the private tracking token of a delivered order, so
 * a review always corresponds to a purchase that actually happened. Reading
 * returns only what the owner has approved.
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ProductReviewRepository reviews;
    private final ProductRepository products;
    private final ShopOrderRepository orders;

    public ReviewController(ProductReviewRepository reviews, ProductRepository products,
                            ShopOrderRepository orders) {
        this.reviews = reviews;
        this.products = products;
        this.orders = orders;
    }

    @GetMapping("/product/{slug}")
    @Transactional(readOnly = true)
    public ReviewList forProduct(@PathVariable String slug) {
        Product p = products.findBySlug(slug)
                .filter(Product::isVisibleToCustomers)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        List<ReviewView> list = reviews.findApprovedFor(p.getId()).stream()
                .map(ReviewView::of)
                .toList();

        double average = list.isEmpty() ? 0
                : Math.round(list.stream().mapToInt(ReviewView::rating).average().orElse(0) * 10) / 10.0;

        return new ReviewList(list, average, list.size());
    }

    /** Tells the tracking page whether this buyer may still write a review. */
    @GetMapping("/eligibility/{token}")
    @Transactional(readOnly = true)
    public Eligibility eligibility(@PathVariable String token) {
        ShopOrder order = orders.findByTrackingToken(token).orElse(null);
        if (order == null) {
            return new Eligibility(false, "We could not find that order.", List.of());
        }
        if (order.getFulfilmentStatus() != FulfilmentStatus.DELIVERED) {
            return new Eligibility(false,
                    "You can write a review once your order has been delivered.", List.of());
        }

        List<Reviewable> pending = order.getItems().stream()
                .map(OrderItem::getVariant)
                .map(v -> v.getProduct())
                .distinct()
                .filter(p -> reviews.findByOrderIdAndProductId(order.getId(), p.getId()).isEmpty())
                .map(p -> new Reviewable(p.getId(), p.getName(), p.getSlug()))
                .toList();

        if (pending.isEmpty()) {
            return new Eligibility(false, "You have already reviewed this order. Thank you.", List.of());
        }
        return new Eligibility(true, null, pending);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<SubmitResult> submit(@Valid @RequestBody ReviewInput in) {
        ShopOrder order = orders.findByTrackingToken(in.trackingToken())
                .orElseThrow(() -> new IllegalArgumentException("We could not find that order."));

        // Only a delivered order can be reviewed. Anything earlier means the
        // customer has not actually used the product yet.
        if (order.getFulfilmentStatus() != FulfilmentStatus.DELIVERED) {
            throw new IllegalStateException(
                    "You can write a review once your order has been delivered.");
        }

        Product product = products.findById(in.productId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        boolean boughtIt = order.getItems().stream()
                .anyMatch(i -> i.getVariant().getProduct().getId().equals(product.getId()));
        if (!boughtIt) {
            throw new IllegalStateException("That product was not part of this order.");
        }

        if (reviews.findByOrderIdAndProductId(order.getId(), product.getId()).isPresent()) {
            throw new IllegalStateException("You have already reviewed this order. Thank you.");
        }

        // First name only, so a review never publishes a customer's full name.
        String firstName = order.getAddress().getFullName().trim().split("\\s+")[0];

        reviews.save(new ProductReview(product, order, firstName,
                in.rating(), trimOrNull(in.title()), trimOrNull(in.body())));

        return ResponseEntity.accepted().body(new SubmitResult(
                "Thank you. Your review has been received and will appear once we have read it."));
    }

    private static String trimOrNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    // ---------- DTOs ----------

    public record ReviewInput(
            @NotBlank String trackingToken,
            Long productId,
            @Min(1) @Max(5) int rating,
            @Size(max = 120) String title,
            @Size(max = 2000) String body) {
    }

    public record Reviewable(Long productId, String productName, String slug) {
    }

    public record Eligibility(boolean canReview, String reason, List<Reviewable> products) {
    }

    public record SubmitResult(String message) {
    }

    public record ReviewList(List<ReviewView> reviews, double averageRating, int count) {
    }

    public record ReviewView(Long id, String displayName, int rating, String title,
                             String body, Instant createdAt, boolean verifiedPurchase) {

        static ReviewView of(ProductReview r) {
            // Always true: there is no route by which an unverified review exists.
            return new ReviewView(r.getId(), r.getDisplayName(), r.getRating(),
                    r.getTitle(), r.getBody(), r.getCreatedAt(), true);
        }
    }
}
