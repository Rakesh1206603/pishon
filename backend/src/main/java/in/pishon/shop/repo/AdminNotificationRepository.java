package in.pishon.shop.repo;

import in.pishon.shop.domain.AdminNotification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminNotificationRepository extends JpaRepository<AdminNotification, Long> {

    long countByReadFlagFalse();

    Page<AdminNotification> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<AdminNotification> findByReadFlagFalseOrderByCreatedAtDesc();
}
