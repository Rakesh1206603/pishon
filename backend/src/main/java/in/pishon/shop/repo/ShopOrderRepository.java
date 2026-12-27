package in.pishon.shop.repo;

import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ShopOrderRepository
        extends JpaRepository<ShopOrder, Long>, JpaSpecificationExecutor<ShopOrder> {

    Optional<ShopOrder> findByOrderRef(String orderRef);

    /** Tracking is by unguessable token, never by the order ref alone. */
    Optional<ShopOrder> findByTrackingToken(String trackingToken);

    Optional<ShopOrder> findByIdempotencyKey(String idempotencyKey);

    long countByFulfilmentStatus(FulfilmentStatus status);

    long countByPaymentStatus(PaymentStatus status);

    List<ShopOrder> findByFulfilmentStatusOrderByPlacedAtAsc(FulfilmentStatus status);

    // Searching is done with a Specification in AdminOrderController rather
    // than a JPQL query with "(:param is null or ...)" guards. PostgreSQL
    // cannot infer the type of a null bind parameter, so it assumed bytea and
    // failed with "function lower(bytea) does not exist". Building only the
    // predicates that are actually needed means no null ever reaches SQL.

    @Query("""
           select coalesce(sum(o.totalPaise), 0) from ShopOrder o
           where o.paymentStatus = :paid and o.placedAt >= :from
           """)
    long sumPaidSince(@Param("paid") PaymentStatus paid, @Param("from") Instant from);

    @Query("""
           select coalesce(sum(o.totalPaise), 0) from ShopOrder o
           where o.paymentMethod = :cod
             and o.paymentStatus <> :paid
             and o.fulfilmentStatus not in (
                 in.pishon.shop.domain.enums.FulfilmentStatus.CANCELLED,
                 in.pishon.shop.domain.enums.FulfilmentStatus.RETURNED)
           """)
    long sumCodPending(@Param("cod") PaymentMethod cod, @Param("paid") PaymentStatus paid);

    long countByPlacedAtAfter(Instant from);
}
