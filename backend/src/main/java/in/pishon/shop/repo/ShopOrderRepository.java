package in.pishon.shop.repo;

import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {

    Optional<ShopOrder> findByOrderRef(String orderRef);

    /** Tracking is by unguessable token, never by the order ref alone. */
    Optional<ShopOrder> findByTrackingToken(String trackingToken);

    Optional<ShopOrder> findByIdempotencyKey(String idempotencyKey);

    long countByFulfilmentStatus(FulfilmentStatus status);

    long countByPaymentStatus(PaymentStatus status);

    List<ShopOrder> findByFulfilmentStatusOrderByPlacedAtAsc(FulfilmentStatus status);

    @Query("""
           select o from ShopOrder o
           where (:status is null or o.fulfilmentStatus = :status)
             and (:paymentStatus is null or o.paymentStatus = :paymentStatus)
             and (:q is null
                  or lower(o.orderRef) like lower(concat('%', :q, '%'))
                  or lower(o.address.fullName) like lower(concat('%', :q, '%'))
                  or o.address.mobile like concat('%', :q, '%'))
           order by o.placedAt desc
           """)
    Page<ShopOrder> search(@Param("q") String q,
                           @Param("status") FulfilmentStatus status,
                           @Param("paymentStatus") PaymentStatus paymentStatus,
                           Pageable pageable);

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
