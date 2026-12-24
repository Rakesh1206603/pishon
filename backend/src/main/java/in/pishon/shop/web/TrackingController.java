package in.pishon.shop.web;

import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.repo.ShopOrderRepository;
import in.pishon.shop.repo.OrderStatusHistoryRepository;
import in.pishon.shop.repo.ShipmentRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

/**
 * Public tracking. Authorised solely by the unguessable token, and deliberately
 * returns a redacted view - never the full address or phone number.
 */
@RestController
@RequestMapping("/api/track")
public class TrackingController {

    private final ShopOrderRepository orders;
    private final OrderStatusHistoryRepository history;
    private final ShipmentRepository shipments;

    public TrackingController(ShopOrderRepository orders, OrderStatusHistoryRepository history,
                              ShipmentRepository shipments) {
        this.orders = orders;
        this.history = history;
        this.shipments = shipments;
    }

    @GetMapping("/{token}")
    public ResponseEntity<TrackingView> track(@PathVariable String token) {
        return orders.findByTrackingToken(token)
                .map(this::toView)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private TrackingView toView(ShopOrder o) {
        List<TimelineEntry> timeline = history
                .findByOrderIdAndCustomerVisibleTrueOrderByChangedAtAsc(o.getId())
                .stream()
                .map(h -> new TimelineEntry(h.getToStatus().name(), h.getNote(), h.getChangedAt()))
                .toList();

        var shipment = shipments.findByOrderId(o.getId()).orElse(null);

        return new TrackingView(
                o.getOrderRef(),
                o.getFulfilmentStatus().name(),
                o.getPaymentStatus().name(),
                o.getTotalPaise(),
                // First name only, enough to confirm they have the right order.
                firstNameOf(o.getAddress().getFullName()),
                // Enough to recognise the destination, not enough to expose it.
                o.getAddress().getCity() + ", " + o.getAddress().getState(),
                maskPincode(o.getAddress().getPincode()),
                shipment == null ? null : shipment.getCourierName(),
                shipment == null ? null : shipment.getAwbNumber(),
                shipment == null ? null : shipment.getCourierTrackingUrl(),
                o.getPlacedAt(),
                timeline);
    }

    private static String firstNameOf(String fullName) {
        return fullName == null ? "" : fullName.trim().split("\\s+")[0];
    }

    private static String maskPincode(String pincode) {
        return pincode == null || pincode.length() < 6 ? "" : pincode.substring(0, 3) + "XXX";
    }

    public record TrackingView(String orderRef, String fulfilmentStatus, String paymentStatus,
                               long totalPaise, String customerFirstName, String destination,
                               String maskedPincode, String courierName, String awbNumber,
                               String courierTrackingUrl, Instant placedAt,
                               List<TimelineEntry> timeline) {
    }

    public record TimelineEntry(String status, String note, Instant at) {
    }
}
