package in.pishon.shop.repo;

import in.pishon.shop.domain.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /** Rows of [productName, unitsSold, revenuePaise] across paid orders only. */
    @Query("""
           select i.productName, sum(i.quantity), sum(i.lineTotalPaise)
           from OrderItem i
           where i.order.paymentStatus = in.pishon.shop.domain.enums.PaymentStatus.PAID
           group by i.productName
           order by sum(i.lineTotalPaise) desc
           """)
    List<Object[]> revenueByProduct();
}
