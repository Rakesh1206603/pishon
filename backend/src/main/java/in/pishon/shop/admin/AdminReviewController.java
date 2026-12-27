package in.pishon.shop.admin;

import in.pishon.shop.domain.ProductReview;
import in.pishon.shop.repo.ProductReviewRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Moderation queue. Any signed-in admin may read; approving is recorded. */
@RestController
@RequestMapping("/api/admin/reviews")
@Transactional(readOnly = true)
public class AdminReviewController {

    private final ProductReviewRepository reviews;

    public AdminReviewController(ProductReviewRepository reviews) {
        this.reviews = reviews;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "false") boolean pendingOnly) {
        List<ProductReview> rows = pendingOnly
                ? reviews.findByApprovedFalseOrderByCreatedAtDesc()
                : reviews.findAllByOrderByCreatedAtDesc();

        return Map.of(
                "rows", rows.stream().map(AdminReviewView::of).toList(),
                "pending", reviews.countByApprovedFalse());
    }

    @GetMapping("/pending-count")
    public Map<String, Long> pendingCount() {
        return Map.of("pending", reviews.countByApprovedFalse());
    }

    /**
     * Approving publishes the review as written. There is no edit endpoint on
     * purpose: changing a customer's words and still calling it their review
     * would be a fabrication.
     */
    @PostMapping("/{id}/approve")
    @Transactional
    public AdminReviewView approve(@PathVariable Long id, @RequestBody ApproveInput in,
                                   @AuthenticationPrincipal Jwt jwt) {
        ProductReview r = reviews.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Review not found"));

        r.setApproved(in.approved());
        r.setModeratedBy(jwt.getSubject());
        r.setModeratedAt(Instant.now());
        return AdminReviewView.of(r);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reviews.findById(id).ifPresent(reviews::delete);
        return ResponseEntity.noContent().build();
    }

    public record ApproveInput(boolean approved) {
    }

    public record AdminReviewView(Long id, String productName, String orderRef,
                                  String displayName, String customerMobile,
                                  int rating, String title, String body,
                                  boolean approved, String moderatedBy,
                                  Instant moderatedAt, Instant createdAt) {

        static AdminReviewView of(ProductReview r) {
            return new AdminReviewView(r.getId(),
                    r.getProduct().getName(),
                    r.getOrder().getOrderRef(),
                    r.getDisplayName(),
                    // Admins see the mobile so they can follow up on a bad review.
                    r.getOrder().getAddress().getMobile(),
                    r.getRating(), r.getTitle(), r.getBody(),
                    r.isApproved(), r.getModeratedBy(), r.getModeratedAt(), r.getCreatedAt());
        }
    }
}
