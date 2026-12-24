package in.pishon.shop.repo;

import in.pishon.shop.domain.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {

    List<OrderStatusHistory> findByOrderIdOrderByChangedAtAsc(Long orderId);

    List<OrderStatusHistory> findByOrderIdAndCustomerVisibleTrueOrderByChangedAtAsc(Long orderId);
}
