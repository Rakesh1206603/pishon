package in.pishon.shop.admin;

import in.pishon.shop.admin.ParcelDtos.*;
import in.pishon.shop.domain.*;
import in.pishon.shop.domain.enums.FulfilmentStatus;
import in.pishon.shop.domain.enums.PaymentStatus;
import in.pishon.shop.repo.BusinessSettingsRepository;
import in.pishon.shop.repo.ShipmentRepository;
import in.pishon.shop.repo.ShopOrderRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/admin/parcels")
public class ParcelController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("d MMM yyyy").withZone(IST);

    private final ShopOrderRepository orders;
    private final ShipmentRepository shipments;
    private final BusinessSettingsRepository settingsRepo;

    public ParcelController(ShopOrderRepository orders, ShipmentRepository shipments,
                            BusinessSettingsRepository settingsRepo) {
        this.orders = orders;
        this.shipments = shipments;
        this.settingsRepo = settingsRepo;
    }

    /** Everything still waiting to be packed or handed to a courier, oldest first. */
    @GetMapping("/queue")
    public List<ParcelRow> queue() {
        return Stream.of(FulfilmentStatus.CONFIRMED, FulfilmentStatus.PACKING,
                        FulfilmentStatus.READY_TO_DISPATCH)
                .flatMap(s -> orders.findByFulfilmentStatusOrderByPlacedAtAsc(s).stream())
                .sorted(Comparator.comparing(ShopOrder::getPlacedAt))
                .map(this::toRow)
                .toList();
    }

    @GetMapping("/{orderId}")
    public ParcelRow one(@PathVariable Long orderId) {
        return toRow(order(orderId));
    }

    @PutMapping("/{orderId}/shipment")
    @Transactional
    public ParcelRow updateShipment(@PathVariable Long orderId,
                                    @Valid @RequestBody ShipmentUpdate req) {
        ShopOrder o = order(orderId);
        Shipment s = shipment(o);

        s.setCourierName(blankToNull(req.courierName()));
        s.setAwbNumber(blankToNull(req.awbNumber()));
        s.setCourierTrackingUrl(blankToNull(req.courierTrackingUrl()));
        s.setWeightGrams(req.weightGrams());
        s.setLengthCm(req.lengthCm());
        s.setWidthCm(req.widthCm());
        s.setHeightCm(req.heightCm());
        s.setDispatchDate(req.dispatchDate() == null || req.dispatchDate().isBlank()
                ? null : LocalDate.parse(req.dispatchDate()));

        return toRow(o);
    }

    @PutMapping("/{orderId}/checklist")
    @Transactional
    public ParcelRow updateChecklist(@PathVariable Long orderId,
                                     @RequestBody ChecklistUpdate req,
                                     @AuthenticationPrincipal Jwt jwt) {
        ShopOrder o = order(orderId);
        Shipment s = shipment(o);

        s.setQuantityVerified(req.quantityVerified());
        s.setCapAndSealChecked(req.capAndSealChecked());
        s.setSafelyPacked(req.safelyPacked());
        s.setLabelAttached(req.labelAttached());
        s.setPickupCompleted(req.pickupCompleted());

        if (s.isChecklistComplete() && s.getPackedAt() == null) {
            s.setPackedByAdmin(jwt.getSubject());
            s.setPackedAt(Instant.now());
        }
        return toRow(o);
    }

    @GetMapping("/{orderId}/label")
    public LabelData label(@PathVariable Long orderId) {
        return toLabel(order(orderId));
    }

    /** Batch printing: one request, many labels, so the admin prints a sheet at a time. */
    @PostMapping("/labels")
    public List<LabelData> labels(@RequestBody LabelBatch batch) {
        return batch.orderIds().stream().map(id -> toLabel(order(id))).toList();
    }

    // ------------------------------------------------------------------

    private LabelData toLabel(ShopOrder o) {
        BusinessSettings b = settingsRepo.findById(1L).orElseThrow();
        Shipment s = shipments.findByOrderId(o.getId()).orElse(null);
        DeliveryAddress a = o.getAddress();

        String senderAddress = notSet(b.getSenderAddress())
                ? String.join(", ", b.getBusinessAddressLine1(), b.getBusinessCity(),
                        b.getBusinessDistrict(), b.getBusinessState() + " - " + b.getBusinessPincode())
                : b.getSenderAddress();

        String contents = o.getItems().stream()
                .map(i -> i.getQuantity() + " x " + i.getProductName() + " " + i.getPackSizeMl() + "ml")
                .reduce((x, y) -> x + ", " + y).orElse("");

        String dims = s == null || s.getLengthCm() == null ? null
                : s.getLengthCm() + " x " + s.getWidthCm() + " x " + s.getHeightCm() + " cm";

        return new LabelData(
                o.getOrderRef(),
                STAMP.format(o.getPlacedAt()),
                b.getBrandName(),
                senderAddress,
                notSet(b.getSupportPhone()) ? null : b.getSupportPhone(),
                notSet(b.getAyushLicenceNo()) ? null : b.getAyushLicenceNo(),
                a.getFullName(),
                a.asLabelBlock(),
                a.getMobile(),
                a.getAltMobile(),
                a.getPincode(),
                o.totalUnits(),
                contents,
                o.codAmountPaise(),
                o.getPaymentStatus() == PaymentStatus.PAID,
                s == null ? null : s.getCourierName(),
                s == null ? null : s.getAwbNumber(),
                s == null ? null : s.getWeightGrams(),
                dims);
    }

    private ParcelRow toRow(ShopOrder o) {
        Shipment s = shipments.findByOrderId(o.getId()).orElse(null);
        return new ParcelRow(o.getId(), o.getOrderRef(), o.getFulfilmentStatus().name(),
                o.getPaymentStatus().name(), o.getPaymentMethod().name(), o.codAmountPaise(),
                o.getAddress().getFullName(), o.getAddress().getCity(), o.getAddress().getState(),
                o.getAddress().getPincode(), o.totalUnits(),
                s == null ? null : s.getCourierName(),
                s == null ? null : s.getAwbNumber(),
                s != null && s.isChecklistComplete(),
                STAMP.format(o.getPlacedAt()));
    }

    private ShopOrder order(Long id) {
        return orders.findById(id).orElseThrow(() -> new IllegalArgumentException("Order not found"));
    }

    private Shipment shipment(ShopOrder o) {
        return shipments.findByOrderId(o.getId()).orElseGet(() -> {
            Shipment s = new Shipment();
            s.setOrder(o);
            return shipments.save(s);
        });
    }

    private static boolean notSet(String v) {
        return v == null || v.isBlank() || BusinessSettings.PLACEHOLDER.equals(v);
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v;
    }
}
