package in.pishon.shop.repo;

import in.pishon.shop.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** Storefront listing. Requires active, published and claims-reviewed all true. */
    @Query("select p from Product p where p.active = true and p.published = true and p.claimsReviewed = true")
    List<Product> findVisibleToCustomers();

    @Query("""
           select p from Product p
           where p.active = true and p.published = true and p.claimsReviewed = true
             and p.featured = true
           """)
    List<Product> findFeatured();

    Optional<Product> findBySlug(String slug);
}
