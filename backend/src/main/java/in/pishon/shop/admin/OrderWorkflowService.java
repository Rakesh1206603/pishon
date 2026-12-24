package in.pishon.shop.admin;

import in.pishon.shop.domain.*;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import in.pishon.shop.notify.NotificationService;
import in.pishon.shop.repo.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Owns every fulfilment status change. Stock movement and payment side effects
 * are driven from here so they can never drift apart from the order's state.
 */
@Service
public class OrderWorkflowService {

    private static final Logger log = LoggerFactory.getLogger(OrderWorkflowService.class);

    private final ShopOrderRepository orders;
    private final OrderStatusHistoryRepository history;
    private final ShipmentRepository shipments;
    private final PaymentRepository payments;
    private final NotificationService notifications;

    public OrderWorkflowService(ShopOrderRepository orders, OrderStatusHistoryRepository history,
                                ShipmentRepository shipments, PaymentRepository payments,
                                NotificationService notifications) {
        this.orders = orders;
        this.history = history;
        this.shipments = shipments;
        this.payments = payments;
        this.notifications = notifications;
    }

    @Transactional
    public ShopOrder changeStatus(Long orderId, FulfilmentStatus next, String note, String actor) {
        ShopOrder order = orders.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        FulfilmentStatus current = order.getFulfilmentStatus();
        if (current == next) {
            return order;
        }
        if (!current.canMoveTo(next)) {
            throw new IllegalStateException(
                    "Cannot move an order from " + current + " to " + next);
        }

        // The packing checklist is only meaningful if it actually blocks dispatch.
        if (next == FulfilmentStatus.READY_TO_DISPATCH) {
            Shipment s = shipments.findByOrderId(order.getId()).orElse(null);
            if (s == null || !s.isChecklistComplete()) {
                throw new IllegalStateException(
                        "Complete the packing checklist before marking this parcel ready to dispatch");
            }
        }

        // Dispatching turns the reservation into a real stock deduction.
        if (next == FulfilmentStatus.SHIPPED && !order.isStockCommitted()) {
            order.getItems().forEach(i -> i.getVariant().commitReservation(i.getQuantity()));
            order.setStockCommitted(true);
            order.setStockReserved(false);
        }

        if (next == FulfilmentStatus.CANCELLED) {
            releaseOrRestock(order);
            if (order.getPaymentStatus() == PaymentStatus.PENDING
                    || order.getPaymentStatus() == PaymentStatus.AWAITING_VERIFICATION) {
                order.setPaymentStatus(PaymentStatus.CANCELLED);
            }
        }

        if (next == FulfilmentStatus.RETURNED) {
            releaseOrRestock(order);
        }

        // A delivered COD parcel means the courier collected the cash.
        if (next == FulfilmentStatus.DELIVERED
                && order.getPaymentMethod() == PaymentMethod.COD
                && order.getPaymentStatus() != PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.PAID);
            payments.findByOrderId(order.getId()).stream().findFirst()
                    .ifPresent(p -> p.setStatus(PaymentStatus.PAID));
            log.info("COD collected on delivery for {}", order.getOrderRef());
        }

        if (next == FulfilmentStatus.DELIVERED) {
            shipment(order).setDeliveredAt(Instant.now());
        }
        if (next == FulfilmentStatus.RETURNED) {
            Shipment s = shipment(order);
            s.setReturnedAt(Instant.now());
            s.setReturnReason(note);
        }

        order.setFulfilmentStatus(next);
        history.save(new OrderStatusHistory(order, current, next, note, actor));

        notifyCustomer(order, next, note);
        lowStockCheck(order);
        return order;
    }

    /** Only the transitions a customer actually cares about generate an email. */
    private void notifyCustomer(ShopOrder order, FulfilmentStatus next, String note) {
        switch (next) {
            case SHIPPED -> {
                Shipment s = shipments.findByOrderId(order.getId()).orElse(null);
                notifications.orderShipped(order,
                        s == null ? null : s.getCourierName(),
                        s == null ? null : s.getAwbNumber());
            }
            case DELIVERED -> notifications.orderDelivered(order);
            case CANCELLED -> notifications.orderCancelled(order, note);
            default -> { /* interim states are noise to the customer */ }
        }
    }

    private void releaseOrRestock(ShopOrder order) {
        if (order.isStockCommitted()) {
            // Already dispatched, so the units come back onto the shelf.
            order.getItems().forEach(i -> i.getVariant().restock(i.getQuantity()));
            order.setStockCommitted(false);
        } else if (order.isStockReserved()) {
            order.getItems().forEach(i -> i.getVariant().releaseReservation(i.getQuantity()));
            order.setStockReserved(false);
        }
    }

    private void lowStockCheck(ShopOrder order) {
        order.getItems().stream()
                .map(OrderItem::getVariant)
                .filter(ProductVariant::isLowStock)
                .forEach(notifications::lowStock);
    }

    private Shipment shipment(ShopOrder order) {
        return shipments.findByOrderId(order.getId()).orElseGet(() -> {
            Shipment s = new Shipment();
            s.setOrder(order);
            return shipments.save(s);
        });
    }

    /** Manual confirmation that a direct UPI payment really landed in the bank. */
    @Transactional
    public ShopOrder verifyUpiPayment(Long orderId, boolean received, String actor, String note) {
        ShopOrder order = orders.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.UPI_MANUAL) {
            throw new IllegalStateException("This order was not placed by direct UPI");
        }

        Payment payment = payments.findByOrderId(orderId).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No payment record"));

        PaymentStatus status = received ? PaymentStatus.PAID : PaymentStatus.FAILED;
        payment.setStatus(status);
        payment.setVerifiedByAdmin(actor);
        payment.setVerifiedAt(Instant.now());
        if (!received) {
            payment.setFailureReason(note);
        }
        order.setPaymentStatus(status);

        history.save(new OrderStatusHistory(order, order.getFulfilmentStatus(),
                order.getFulfilmentStatus(),
                received ? "UPI payment verified by " + actor : "UPI payment not found: " + note,
                actor));

        log.info("UPI verification for {} by {} -> {}", order.getOrderRef(), actor, status);
        return order;
    }

    @Transactional
    public void setAdminNotes(Long orderId, String notes) {
        orders.findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found"))
                .setAdminNotes(notes);
    }
}
