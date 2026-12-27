package in.pishon.shop.repo;

import in.pishon.shop.domain.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    @Query("""
           select r from ProductReview r
           where r.product.id = :productId and r.approved = true
           order by r.createdAt desc
           """)
    List<ProductReview> findApprovedFor(@Param("productId") Long productId);

    @Query("""
           select coalesce(avg(r.rating), 0), count(r)
           from ProductReview r
           where r.product.id = :productId and r.approved = true
           """)
    Object[] ratingSummaryFor(@Param("productId") Long productId);

    List<ProductReview> findByApprovedFalseOrderByCreatedAtDesc();

    long countByApprovedFalse();

    Optional<ProductReview> findByOrderIdAndProductId(Long orderId, Long productId);

    List<ProductReview> findAllByOrderByCreatedAtDesc();
}
