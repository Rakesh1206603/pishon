package in.pishon.shop.admin;

import in.pishon.shop.admin.AdminDtos.*;
import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentStatus;
import in.pishon.shop.repo.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final ShopOrderRepository orders;
    private final ShipmentRepository shipments;
    private final OrderStatusHistoryRepository history;
    private final PaymentRepository payments;
    private final OrderWorkflowService workflow;
    private final in.pishon.shop.notify.NotificationService notifications;

    public AdminOrderController(ShopOrderRepository orders, ShipmentRepository shipments,
                                OrderStatusHistoryRepository history, PaymentRepository payments,
                                OrderWorkflowService workflow,
                                in.pishon.shop.notify.NotificationService notifications) {
        this.orders = orders;
        this.shipments = shipments;
        this.history = history;
        this.payments = payments;
        this.workflow = workflow;
        this.notifications = notifications;
    }

    @GetMapping
    public Map<String, Object> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) FulfilmentStatus status,
            @RequestParam(required = false) PaymentStatus paymentStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<ShopOrder> result = orders.findAll(
                filter(q, status, paymentStatus),
                PageRequest.of(page, Math.min(size, 100),
                        Sort.by(Sort.Direction.DESC, "placedAt")));

        List<OrderRow> rows = result.getContent().stream()
                .map(o -> OrderRow.of(o, shipments.findByOrderId(o.getId()).orElse(null)))
                .toList();

        return Map.of(
                "rows", rows,
                "page", result.getNumber(),
                "size", result.getSize(),
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages());
    }

    /**
     * Only the predicates actually supplied are added, so a blank filter never
     * sends a null bind parameter to the database. PostgreSQL cannot infer the
     * type of such a parameter and previously failed the whole query with
     * "function lower(bytea) does not exist".
     */
    private Specification<ShopOrder> filter(String q, FulfilmentStatus status,
                                            PaymentStatus paymentStatus) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("fulfilmentStatus"), status));
            }
            if (paymentStatus != null) {
                predicates.add(cb.equal(root.get("paymentStatus"), paymentStatus));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                Join<Object, Object> address = root.join("address");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("orderRef")), like),
                        cb.like(cb.lower(address.get("fullName")), like),
                        cb.like(address.get("mobile"), like)));
            }

            return predicates.isEmpty()
                    ? cb.conjunction()
                    : cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDetail> detail(@PathVariable Long id) {
        return orders.findById(id).map(this::toDetail).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/status")
    public OrderDetail changeStatus(@PathVariable Long id,
                                    @Valid @RequestBody StatusChangeRequest req,
                                    @AuthenticationPrincipal Jwt jwt) {
        FulfilmentStatus next = FulfilmentStatus.valueOf(req.status());
        return toDetail(workflow.changeStatus(id, next, req.note(), jwt.getSubject()));
    }

    @PostMapping("/{id}/notes")
    public ResponseEntity<Void> notes(@PathVariable Long id, @RequestBody NotesRequest req) {
        workflow.setAdminNotes(id, req.notes());
        return ResponseEntity.noContent().build();
    }

    /** Human confirmation that a direct UPI payment actually arrived. */
    @PostMapping("/{id}/verify-upi")
    public OrderDetail verifyUpi(@PathVariable Long id,
                                 @RequestBody UpiVerifyRequest req,
                                 @AuthenticationPrincipal Jwt jwt) {
        return toDetail(workflow.verifyUpiPayment(id, req.received(), jwt.getSubject(), req.note()));
    }

    private OrderDetail toDetail(ShopOrder o) {
        List<ItemRow> items = o.getItems().stream()
                .map(i -> new ItemRow(i.getProductName(), i.getSku(), i.getPackSizeMl(),
                        i.getQuantity(), i.getUnitPricePaise(), i.getMrpPaise(),
                        i.getLineTotalPaise(), i.getImageUrl()))
                .toList();

        List<HistoryEntry> hist = history.findByOrderIdOrderByChangedAtAsc(o.getId()).stream()
                .map(h -> new HistoryEntry(
                        h.getFromStatus() == null ? null : h.getFromStatus().name(),
                        h.getToStatus().name(), h.getNote(), h.getChangedBy(), h.getChangedAt()))
                .toList();

        List<PaymentView> pays = payments.findByOrderId(o.getId()).stream()
                .map(p -> new PaymentView(p.getMethod().name(), p.getStatus().name(),
                        p.getAmountPaise(), p.getGatewayPaymentId(), p.getClaimedUtr(),
                        p.getVerifiedByAdmin(), p.getVerifiedAt(), p.getFailureReason()))
                .toList();

        List<String> allowedNext = o.getFulfilmentStatus().allowedNext().stream()
                .map(Enum::name).sorted().toList();

        return new OrderDetail(o.getId(), o.getOrderRef(), o.getPlacedAt(),
                o.getSubtotalPaise(), o.getDiscountPaise(), o.getShippingPaise(), o.getGstPaise(),
                o.getTotalPaise(), o.codAmountPaise(), o.getCouponCode(),
                o.getPaymentMethod().name(), o.getPaymentStatus().name(),
                o.getFulfilmentStatus().name(), allowedNext, o.getAdminNotes(),
                o.getTrackingToken(), AddressView.of(o.getAddress()), items,
                ShipmentView.of(shipments.findByOrderId(o.getId()).orElse(null)), hist, pays,
                notifications.whatsappLinkFor(o));
    }
}
