package in.pishon.shop.admin;

import in.pishon.shop.domain.*;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {
    }

    /** Row in the order table. Deliberately omits the full address. */
    public record OrderRow(Long id, String orderRef, Instant placedAt, String customerName,
                           String customerMobile, String city, String state, int units,
                           long totalPaise, String paymentMethod, String paymentStatus,
                           String fulfilmentStatus, String courierName, String awbNumber) {

        public static OrderRow of(ShopOrder o, Shipment s) {
            return new OrderRow(o.getId(), o.getOrderRef(), o.getPlacedAt(),
                    o.getAddress().getFullName(), o.getAddress().getMobile(),
                    o.getAddress().getCity(), o.getAddress().getState(),
                    o.totalUnits(), o.getTotalPaise(),
                    o.getPaymentMethod().name(), o.getPaymentStatus().name(),
                    o.getFulfilmentStatus().name(),
                    s == null ? null : s.getCourierName(),
                    s == null ? null : s.getAwbNumber());
        }
    }

    public record ItemRow(String productName, String sku, int packSizeMl, int quantity,
                          long unitPricePaise, long mrpPaise, long lineTotalPaise, String imageUrl) {
    }

    public record AddressView(String fullName, String mobile, String altMobile, String email,
                              String houseNo, String building, String street, String area,
                              String landmark, String city, String district, String state,
                              String pincode, String deliveryInstructions, String labelBlock) {

        public static AddressView of(DeliveryAddress a) {
            return new AddressView(a.getFullName(), a.getMobile(), a.getAltMobile(), a.getEmail(),
                    a.getHouseNo(), a.getBuilding(), a.getStreet(), a.getArea(), a.getLandmark(),
                    a.getCity(), a.getDistrict(), a.getState(), a.getPincode(),
                    a.getDeliveryInstructions(), a.asLabelBlock());
        }
    }

    public record ShipmentView(String courierName, String awbNumber, String courierTrackingUrl,
                               Integer weightGrams, Integer lengthCm, Integer widthCm, Integer heightCm,
                               String dispatchDate, boolean quantityVerified, boolean capAndSealChecked,
                               boolean safelyPacked, boolean labelAttached, boolean pickupCompleted,
                               boolean checklistComplete, String packedByAdmin) {

        public static ShipmentView of(Shipment s) {
            if (s == null) {
                return null;
            }
            return new ShipmentView(s.getCourierName(), s.getAwbNumber(), s.getCourierTrackingUrl(),
                    s.getWeightGrams(), s.getLengthCm(), s.getWidthCm(), s.getHeightCm(),
                    s.getDispatchDate() == null ? null : s.getDispatchDate().toString(),
                    s.isQuantityVerified(), s.isCapAndSealChecked(), s.isSafelyPacked(),
                    s.isLabelAttached(), s.isPickupCompleted(), s.isChecklistComplete(),
                    s.getPackedByAdmin());
        }
    }

    public record HistoryEntry(String fromStatus, String toStatus, String note,
                               String changedBy, Instant changedAt) {
    }

    public record PaymentView(String method, String status, long amountPaise, String gatewayPaymentId,
                              String claimedUtr, String verifiedByAdmin, Instant verifiedAt,
                              String failureReason) {
    }

    /** Full order view. Only authenticated admins reach this. */
    public record OrderDetail(Long id, String orderRef, Instant placedAt, long subtotalPaise,
                              long discountPaise, long shippingPaise, long gstPaise, long totalPaise,
                              long codAmountPaise, String couponCode, String paymentMethod,
                              String paymentStatus, String fulfilmentStatus, List<String> allowedNext,
                              String adminNotes, String trackingToken, AddressView address,
                              List<ItemRow> items, ShipmentView shipment,
                              List<HistoryEntry> history, List<PaymentView> payments,
                              /** Free click-to-chat link, prefilled. Not the paid WhatsApp API. */
                              String whatsappLink) {
    }

    public record StatusChangeRequest(@NotNull String status, String note) {
    }

    public record NotesRequest(String notes) {
    }

    public record UpiVerifyRequest(boolean received, String note) {
    }

    public record DashboardStats(
            long totalOrders, long newOrders, long confirmed, long packing, long readyToDispatch,
            long shipped, long outForDelivery, long delivered, long cancelled, long returned,
            long paidOrders, long unpaidOrders, long awaitingUpiVerification,
            long totalSalesPaise, long salesTodayPaise, long sales7dPaise, long sales30dPaise,
            long codPendingPaise, long ordersToday, long unreadNotifications,
            List<StockRow> lowStock, List<SeriesPoint> daily, List<ProductRevenue> byProduct) {
    }

    public record StockRow(String sku, String productName, int packSizeMl,
                           int stockOnHand, int reserved, int sellable, int threshold) {
    }

    public record SeriesPoint(String label, long salesPaise, long orders) {
    }

    public record ProductRevenue(String productName, long units, long revenuePaise) {
    }

    public record NotificationRow(Long id, String kind, String title, String body,
                                  Long orderId, String orderRef, boolean read, Instant createdAt) {

        public static NotificationRow of(AdminNotification n) {
            return new NotificationRow(n.getId(), n.getKind().name(), n.getTitle(), n.getBody(),
                    n.getOrderId(), n.getOrderRef(), n.isReadFlag(), n.getCreatedAt());
        }
    }
}
