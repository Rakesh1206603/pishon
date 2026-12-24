package in.pishon.shop.admin;

import in.pishon.shop.admin.AdminDtos.NotificationRow;
import in.pishon.shop.repo.AdminNotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/notifications")
public class AdminNotificationController {

    private final AdminNotificationRepository repo;

    public AdminNotificationController(AdminNotificationRepository repo) {
        this.repo = repo;
    }

    /** Polled by the dashboard so an order placed while it was closed still shows. */
    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "30") int size) {
        List<NotificationRow> rows = repo
                .findAllByOrderByCreatedAtDesc(PageRequest.of(0, Math.min(size, 100)))
                .getContent().stream().map(NotificationRow::of).toList();

        return Map.of("rows", rows, "unread", repo.countByReadFlagFalse());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("unread", repo.countByReadFlagFalse());
    }

    @PostMapping("/{id}/read")
    @Transactional
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        repo.findById(id).ifPresent(n -> n.setReadFlag(true));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    @Transactional
    public ResponseEntity<Void> markAllRead() {
        repo.findByReadFlagFalseOrderByCreatedAtDesc().forEach(n -> n.setReadFlag(true));
        return ResponseEntity.noContent().build();
    }
}
