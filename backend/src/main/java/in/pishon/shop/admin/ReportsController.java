package in.pishon.shop.admin;

import in.pishon.shop.domain.OrderItem;
import in.pishon.shop.domain.Shipment;
import in.pishon.shop.domain.ShopOrder;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentMethod;
import in.pishon.shop.domain.enums.PaymentStatus;
import in.pishon.shop.repo.ProductVariantRepository;
import in.pishon.shop.repo.ShipmentRepository;
import in.pishon.shop.repo.ShopOrderRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Owner-only. Enforced in SecurityConfig by path.
 *
 * <p>Read-only transactional at class level: open-in-view is disabled, so
 * walking a lazy association (variant to product) outside a transaction throws.
 */
@RestController
@RequestMapping("/api/admin/reports")
@Transactional(readOnly = true)
public class ReportsController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(IST);
    private static final DateTimeFormatter FILE_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmm").withZone(IST);

    private final ShopOrderRepository orders;
    private final ShipmentRepository shipments;
    private final ProductVariantRepository variants;

    public ReportsController(ShopOrderRepository orders, ShipmentRepository shipments,
                             ProductVariantRepository variants) {
        this.orders = orders;
        this.shipments = shipments;
        this.variants = variants;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(@RequestParam(defaultValue = "30") int days) {
        LocalDate today = LocalDate.now(IST);
        Instant from = today.minusDays(days - 1L).atStartOfDay(IST).toInstant();

        List<ShopOrder> all = orders.findAll();
        List<ShopOrder> window = all.stream()
                .filter(o -> o.getPlacedAt().isAfter(from)).toList();

        long gross = window.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID)
                .mapToLong(ShopOrder::getTotalPaise).sum();

        long refunded = window.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.REFUNDED)
                .mapToLong(ShopOrder::getTotalPaise).sum();

        Map<String, Long> byMethod = window.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID)
                .collect(Collectors.groupingBy(o -> o.getPaymentMethod().name(),
                        Collectors.summingLong(ShopOrder::getTotalPaise)));

        Map<String, Long> countByMethod = window.stream()
                .collect(Collectors.groupingBy(o -> o.getPaymentMethod().name(), Collectors.counting()));

        return Map.ofEntries(
                Map.entry("days", days),
                Map.entry("orders", window.size()),
                Map.entry("grossSalesPaise", gross),
                Map.entry("refundedPaise", refunded),
                Map.entry("netSalesPaise", gross - refunded),
                Map.entry("cancelled", count(window, FulfilmentStatus.CANCELLED)),
                Map.entry("returned", count(window, FulfilmentStatus.RETURNED)),
                Map.entry("delivered", count(window, FulfilmentStatus.DELIVERED)),
                Map.entry("codPendingPaise", orders.sumCodPending(PaymentMethod.COD, PaymentStatus.PAID)),
                Map.entry("salesByMethodPaise", byMethod),
                Map.entry("ordersByMethod", countByMethod),
                Map.entry("daily", daily(all, days)),
                Map.entry("weekly", weekly(all)),
                Map.entry("monthly", monthly(all)));
    }

    @GetMapping(value = "/orders.csv", produces = "text/csv")
    public ResponseEntity<String> ordersCsv() {
        StringBuilder sb = new StringBuilder();
        row(sb, "Order ID", "Placed", "Customer", "Mobile", "Address", "City", "District",
                "State", "PIN", "Items", "Units", "Subtotal", "Discount", "Shipping",
                "GST (incl)", "Total", "Payment method", "Payment status", "Parcel status",
                "Courier", "AWB", "Coupon");

        for (ShopOrder o : orders.findAll()) {
            Shipment s = shipments.findByOrderId(o.getId()).orElse(null);
            String items = o.getItems().stream()
                    .map(i -> i.getQuantity() + "x " + i.getProductName() + " " + i.getPackSizeMl() + "ml")
                    .collect(Collectors.joining("; "));

            row(sb, o.getOrderRef(), STAMP.format(o.getPlacedAt()),
                    o.getAddress().getFullName(), o.getAddress().getMobile(),
                    o.getAddress().asLabelBlock().replace('\n', ' '),
                    o.getAddress().getCity(), o.getAddress().getDistrict(),
                    o.getAddress().getState(), o.getAddress().getPincode(),
                    items, String.valueOf(o.totalUnits()),
                    rupees(o.getSubtotalPaise()), rupees(o.getDiscountPaise()),
                    rupees(o.getShippingPaise()), rupees(o.getGstPaise()), rupees(o.getTotalPaise()),
                    o.getPaymentMethod().name(), o.getPaymentStatus().name(),
                    o.getFulfilmentStatus().name(),
                    s == null ? "" : nz(s.getCourierName()), s == null ? "" : nz(s.getAwbNumber()),
                    nz(o.getCouponCode()));
        }
        return csv(sb, "pishon-orders-" + FILE_STAMP.format(Instant.now()) + ".csv");
    }

    @GetMapping(value = "/inventory.csv", produces = "text/csv")
    public ResponseEntity<String> inventoryCsv() {
        StringBuilder sb = new StringBuilder();
        row(sb, "SKU", "Product", "Pack size (ml)", "MRP", "Selling price", "Stock on hand",
                "Reserved", "Sellable", "Low stock threshold", "Weight (g)", "Active");

        variants.findAll().forEach(v -> row(sb, v.getSku(), v.getProduct().getName(),
                String.valueOf(v.getPackSizeMl()), rupees(v.getMrpPaise()), rupees(v.getSalePricePaise()),
                String.valueOf(v.getStockOnHand()), String.valueOf(v.getReservedQty()),
                String.valueOf(v.getSellableQty()), String.valueOf(v.getLowStockThreshold()),
                String.valueOf(v.getGrossWeightGrams()), String.valueOf(v.isActive())));

        return csv(sb, "pishon-inventory-" + FILE_STAMP.format(Instant.now()) + ".csv");
    }

    @GetMapping(value = "/products.csv", produces = "text/csv")
    public ResponseEntity<String> productRevenueCsv() {
        Map<String, long[]> totals = new LinkedHashMap<>();

        for (ShopOrder o : orders.findAll()) {
            if (o.getPaymentStatus() != PaymentStatus.PAID) {
                continue;
            }
            for (OrderItem i : o.getItems()) {
                long[] t = totals.computeIfAbsent(i.getProductName() + " " + i.getPackSizeMl() + "ml",
                        k -> new long[2]);
                t[0] += i.getQuantity();
                t[1] += i.getLineTotalPaise();
            }
        }

        StringBuilder sb = new StringBuilder();
        row(sb, "Product", "Units sold", "Revenue");
        totals.forEach((name, t) -> row(sb, name, String.valueOf(t[0]), rupees(t[1])));

        return csv(sb, "pishon-product-revenue-" + FILE_STAMP.format(Instant.now()) + ".csv");
    }

    // ------------------------------------------------------------------

    private long count(List<ShopOrder> list, FulfilmentStatus status) {
        return list.stream().filter(o -> o.getFulfilmentStatus() == status).count();
    }

    private List<Map<String, Object>> daily(List<ShopOrder> all, int days) {
        LocalDate today = LocalDate.now(IST);
        List<Map<String, Object>> out = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            out.add(bucket(d.format(DateTimeFormatter.ofPattern("d MMM")), all,
                    o -> LocalDate.ofInstant(o.getPlacedAt(), IST).equals(d)));
        }
        return out;
    }

    private List<Map<String, Object>> weekly(List<ShopOrder> all) {
        LocalDate today = LocalDate.now(IST);
        List<Map<String, Object>> out = new ArrayList<>();
        for (int w = 11; w >= 0; w--) {
            LocalDate start = today.minusWeeks(w).with(DayOfWeek.MONDAY);
            LocalDate end = start.plusDays(6);
            out.add(bucket(start.format(DateTimeFormatter.ofPattern("d MMM")), all, o -> {
                LocalDate d = LocalDate.ofInstant(o.getPlacedAt(), IST);
                return !d.isBefore(start) && !d.isAfter(end);
            }));
        }
        return out;
    }

    private List<Map<String, Object>> monthly(List<ShopOrder> all) {
        YearMonth now = YearMonth.now(IST);
        List<Map<String, Object>> out = new ArrayList<>();
        for (int m = 11; m >= 0; m--) {
            YearMonth ym = now.minusMonths(m);
            out.add(bucket(ym.format(DateTimeFormatter.ofPattern("MMM yy")), all,
                    o -> YearMonth.from(LocalDate.ofInstant(o.getPlacedAt(), IST)).equals(ym)));
        }
        return out;
    }

    private Map<String, Object> bucket(String label, List<ShopOrder> all,
                                       java.util.function.Predicate<ShopOrder> in) {
        List<ShopOrder> match = all.stream().filter(in).toList();
        long sales = match.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID)
                .mapToLong(ShopOrder::getTotalPaise).sum();
        return Map.of("label", label, "salesPaise", sales, "orders", match.size());
    }

    private ResponseEntity<String> csv(StringBuilder body, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                // Byte-order mark so Excel opens UTF-8 (and Tamil text) correctly.
                .body("﻿" + body);
    }

    private static void row(StringBuilder sb, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells[i]));
        }
        sb.append("\r\n");
    }

    /**
     * Quotes the cell, and neutralises values a spreadsheet would execute as a
     * formula - a customer could otherwise put "=..." in their name field.
     */
    private static String escape(String value) {
        String v = value == null ? "" : value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return '"' + v.replace("\"", "\"\"") + '"';
    }

    private static String rupees(long paise) {
        return BigDecimal.valueOf(paise).movePointLeft(2).toPlainString();
    }

    private static String nz(String v) {
        return v == null ? "" : v;
    }
}
