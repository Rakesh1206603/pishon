package in.pishon.shop.repo;

import in.pishon.shop.domain.ProductVariant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    /**
     * Pessimistic lock while reserving stock. Without it, two simultaneous
     * checkouts can both read the last unit and both succeed.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from ProductVariant v where v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(Long id);

    @Query("select v from ProductVariant v where v.active = true and (v.stockOnHand - v.reservedQty) <= v.lowStockThreshold")
    List<ProductVariant> findLowStock();

    Optional<ProductVariant> findBySku(String sku);
}
