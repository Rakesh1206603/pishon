package in.pishon.shop.admin;

import in.pishon.shop.admin.AdminDtos.*;
import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import in.pishon.shop.repo.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM");

    private final ShopOrderRepository orders;
    private final ProductVariantRepository variants;
    private final OrderItemRepository items;
    private final AdminNotificationRepository notifications;

    public AdminDashboardController(ShopOrderRepository orders, ProductVariantRepository variants,
                                    OrderItemRepository items,
                                    AdminNotificationRepository notifications) {
        this.orders = orders;
        this.variants = variants;
        this.items = items;
        this.notifications = notifications;
    }

    // Low-stock rows walk variant -> product, which is lazy; without a
    // transaction that throws once any variant actually falls below threshold.
    @GetMapping
    @Transactional(readOnly = true)
    public DashboardStats stats(@RequestParam(defaultValue = "14") int days) {
        Instant startOfToday = LocalDate.now(IST).atStartOfDay(IST).toInstant();
        Instant from7 = startOfToday.minus(Duration.ofDays(7));
        Instant from30 = startOfToday.minus(Duration.ofDays(30));
        Instant epoch = Instant.EPOCH;

        List<StockRow> lowStock = variants.findLowStock().stream()
                .map(v -> new StockRow(v.getSku(), v.getProduct().getName(), v.getPackSizeMl(),
                        v.getStockOnHand(), v.getReservedQty(), v.getSellableQty(),
                        v.getLowStockThreshold()))
                .toList();

        List<ProductRevenue> byProduct = items.revenueByProduct().stream()
                .map(r -> new ProductRevenue((String) r[0],
                        ((Number) r[1]).longValue(), ((Number) r[2]).longValue()))
                .toList();

        return new DashboardStats(
                orders.count(),
                orders.countByFulfilmentStatus(FulfilmentStatus.NEW_ORDER),
                orders.countByFulfilmentStatus(FulfilmentStatus.CONFIRMED),
                orders.countByFulfilmentStatus(FulfilmentStatus.PACKING),
                orders.countByFulfilmentStatus(FulfilmentStatus.READY_TO_DISPATCH),
                orders.countByFulfilmentStatus(FulfilmentStatus.SHIPPED),
                orders.countByFulfilmentStatus(FulfilmentStatus.OUT_FOR_DELIVERY),
                orders.countByFulfilmentStatus(FulfilmentStatus.DELIVERED),
                orders.countByFulfilmentStatus(FulfilmentStatus.CANCELLED),
                orders.countByFulfilmentStatus(FulfilmentStatus.RETURNED),
                orders.countByPaymentStatus(PaymentStatus.PAID),
                orders.countByPaymentStatus(PaymentStatus.PENDING),
                orders.countByPaymentStatus(PaymentStatus.AWAITING_VERIFICATION),
                orders.sumPaidSince(PaymentStatus.PAID, epoch),
                orders.sumPaidSince(PaymentStatus.PAID, startOfToday),
                orders.sumPaidSince(PaymentStatus.PAID, from7),
                orders.sumPaidSince(PaymentStatus.PAID, from30),
                orders.sumCodPending(PaymentMethod.COD, PaymentStatus.PAID),
                orders.countByPlacedAtAfter(startOfToday),
                notifications.countByReadFlagFalse(),
                lowStock,
                dailySeries(Math.min(Math.max(days, 7), 60)),
                byProduct);
    }

    /**
     * Built in memory from paid orders. Fine at this volume; if the shop grows
     * past a few thousand orders this should become a grouped SQL query.
     */
    private List<SeriesPoint> dailySeries(int days) {
        LocalDate today = LocalDate.now(IST);
        Instant from = today.minusDays(days - 1L).atStartOfDay(IST).toInstant();

        Map<LocalDate, List<ShopOrder>> byDay = orders.findAll().stream()
                .filter(o -> o.getPlacedAt().isAfter(from))
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID)
                .collect(Collectors.groupingBy(o -> LocalDate.ofInstant(o.getPlacedAt(), IST)));

        List<SeriesPoint> series = new ArrayList<>(days);
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            List<ShopOrder> dayOrders = byDay.getOrDefault(d, List.of());
            series.add(new SeriesPoint(
                    d.format(DAY),
                    dayOrders.stream().mapToLong(ShopOrder::getTotalPaise).sum(),
                    dayOrders.size()));
        }
        return series;
    }
}
