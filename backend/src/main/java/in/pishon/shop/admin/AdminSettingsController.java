package in.pishon.shop.admin;

import in.pishon.shop.config.FileStorageService;
import in.pishon.shop.domain.BusinessSettings;
import in.pishon.shop.repo.BusinessSettingsRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** Owner-only. Enforced in SecurityConfig by path. */
@RestController
@RequestMapping("/api/admin/settings")
public class AdminSettingsController {

    private final BusinessSettingsRepository repo;
    private final FileStorageService storage;

    public AdminSettingsController(BusinessSettingsRepository repo, FileStorageService storage) {
        this.repo = repo;
        this.storage = storage;
    }

    @GetMapping
    public SettingsView get() {
        return SettingsView.of(settings());
    }

    @PutMapping
    @Transactional
    public SettingsView update(@RequestBody SettingsView in) {
        BusinessSettings s = settings();

        s.setBrandName(orKeep(in.brandName(), s.getBrandName()));
        s.setBusinessAddressLine1(in.businessAddressLine1());
        s.setBusinessAddressLine2(in.businessAddressLine2());
        s.setBusinessCity(in.businessCity());
        s.setBusinessDistrict(in.businessDistrict());
        s.setBusinessState(in.businessState());
        s.setBusinessPincode(in.businessPincode());
        s.setSupportPhone(in.supportPhone());
        s.setWhatsappNumber(in.whatsappNumber());
        s.setBusinessEmail(in.businessEmail());
        s.setGstin(in.gstin());
        s.setAyushLicenceNo(in.ayushLicenceNo());
        s.setUdyamNumber(in.udyamNumber());
        s.setSenderAddress(in.senderAddress());

        s.setFlatShippingPaise(in.flatShippingPaise());
        s.setFreeShippingAbovePaise(in.freeShippingAbovePaise());
        s.setCodExtraFeePaise(in.codExtraFeePaise());
        s.setCodEnabled(in.codEnabled());
        s.setUpiManualEnabled(in.upiManualEnabled());
        s.setCashfreeEnabled(in.cashfreeEnabled());

        s.setNotifyEmail(in.notifyEmail());
        s.setNotifyBrowserPush(in.notifyBrowserPush());
        s.setNotifySound(in.notifySound());

        s.setAboutUs(in.aboutUs());
        s.setReturnPolicy(in.returnPolicy());
        s.setPrivacyPolicy(in.privacyPolicy());
        s.setTermsAndConditions(in.termsAndConditions());
        s.setShippingPolicy(in.shippingPolicy());

        return SettingsView.of(s);
    }

    /**
     * Going LIVE is refused while required details are missing, so the shop
     * cannot start taking real money with an incomplete legal footer.
     */
    @PostMapping("/payment-mode")
    @Transactional
    public Map<String, Object> setPaymentMode(@RequestBody Map<String, String> body) {
        BusinessSettings s = settings();
        String mode = "LIVE".equalsIgnoreCase(body.get("mode")) ? "LIVE" : "TEST";

        if ("LIVE".equals(mode) && !s.isReadyToGoLive()) {
            throw new IllegalStateException(
                    "Complete these settings before going live: " + String.join(", ", s.missingForGoLive()));
        }
        s.setPaymentMode(mode);
        return Map.of("paymentMode", s.getPaymentMode(), "readyToGoLive", s.isReadyToGoLive());
    }

    @PostMapping("/logo")
    @Transactional
    public Map<String, String> uploadLogo(@RequestParam("file") MultipartFile file) {
        String path = storage.store(file, "logo");
        settings().setLogoPath(path);
        return Map.of("logoPath", path);
    }

    private BusinessSettings settings() {
        return repo.findById(1L).orElseThrow(() -> new IllegalStateException("Settings row missing"));
    }

    private static String orKeep(String value, String current) {
        return value == null || value.isBlank() ? current : value;
    }

    public record SettingsView(
            String brandName, String logoPath,
            String businessAddressLine1, String businessAddressLine2, String businessCity,
            String businessDistrict, String businessState, String businessPincode,
            String supportPhone, String whatsappNumber, String businessEmail,
            String gstin, String ayushLicenceNo, String udyamNumber, String senderAddress,
            long flatShippingPaise, long freeShippingAbovePaise, long codExtraFeePaise,
            boolean codEnabled, boolean upiManualEnabled, boolean cashfreeEnabled,
            String paymentMode,
            boolean notifyEmail, boolean notifyBrowserPush, boolean notifySound,
            String aboutUs, String returnPolicy, String privacyPolicy, String termsAndConditions,
            String shippingPolicy,
            boolean readyToGoLive, List<String> missingForGoLive) {

        static SettingsView of(BusinessSettings s) {
            return new SettingsView(
                    s.getBrandName(), s.getLogoPath(),
                    s.getBusinessAddressLine1(), s.getBusinessAddressLine2(), s.getBusinessCity(),
                    s.getBusinessDistrict(), s.getBusinessState(), s.getBusinessPincode(),
                    s.getSupportPhone(), s.getWhatsappNumber(), s.getBusinessEmail(),
                    s.getGstin(), s.getAyushLicenceNo(), s.getUdyamNumber(), s.getSenderAddress(),
                    s.getFlatShippingPaise(), s.getFreeShippingAbovePaise(), s.getCodExtraFeePaise(),
                    s.isCodEnabled(), s.isUpiManualEnabled(), s.isCashfreeEnabled(),
                    s.getPaymentMode(),
                    s.isNotifyEmail(), s.isNotifyBrowserPush(), s.isNotifySound(),
                    s.getAboutUs(), s.getReturnPolicy(), s.getPrivacyPolicy(), s.getTermsAndConditions(),
                    s.getShippingPolicy(),
                    s.isReadyToGoLive(), s.missingForGoLive());
        }
    }
}
