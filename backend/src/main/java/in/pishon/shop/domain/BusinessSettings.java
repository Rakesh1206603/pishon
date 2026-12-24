package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Single-row table holding everything the owner can edit without a redeploy.
 * Fields left at their placeholder values block go-live (see {@link #isReadyToGoLive()}).
 */
@Entity
@Table(name = "business_settings")
@Getter
@Setter
@NoArgsConstructor
public class BusinessSettings {

    public static final String PLACEHOLDER = "NOT_SET";

    @Id
    private Long id = 1L;

    @Column(nullable = false)
    private String brandName = "Pishon Ayurvedic Herbal Products";

    /** Served from the storefront; replaced by the owner uploading the real file. */
    @Column(nullable = false)
    private String logoPath = "/brand/logo.png";

    private String businessAddressLine1 = "276, Railway Feeder Road, 4th Street";
    private String businessAddressLine2 = "Aundipatti";
    private String businessCity = "Aundipatti";
    private String businessDistrict = "Theni";
    private String businessState = "Tamil Nadu";
    private String businessPincode = "625512";

    private String supportPhone = PLACEHOLDER;
    private String whatsappNumber = PLACEHOLDER;
    private String businessEmail = PLACEHOLDER;
    private String gstin = PLACEHOLDER;
    private String ayushLicenceNo = PLACEHOLDER;
    private String udyamNumber = "UDYAM-TN-23-0080863";

    /** Printed as the sender block on shipping labels. */
    @Column(length = 1000)
    private String senderAddress = PLACEHOLDER;

    private long flatShippingPaise = 5900;
    private long freeShippingAbovePaise = 49900;
    private long codExtraFeePaise = 0;
    private boolean codEnabled = true;
    private boolean upiManualEnabled = true;
    private boolean cashfreeEnabled = false;

    /** TEST keeps the gateway in sandbox. LIVE requires completed settings. */
    @Column(nullable = false)
    private String paymentMode = "TEST";

    private boolean notifyEmail = false;
    private boolean notifyBrowserPush = false;
    private boolean notifySound = true;

    /** Cashfree's onboarding checklist names "About us" explicitly. */
    @Column(length = 8000)
    private String aboutUs = PLACEHOLDER;

    @Column(length = 8000)
    private String returnPolicy = PLACEHOLDER;

    @Column(length = 8000)
    private String privacyPolicy = PLACEHOLDER;

    @Column(length = 8000)
    private String termsAndConditions = PLACEHOLDER;

    @Column(length = 8000)
    private String shippingPolicy = PLACEHOLDER;

    /**
     * The gateway reviewer and the law both need these. Going LIVE is refused
     * until every one of them is filled in.
     */
    public java.util.List<String> missingForGoLive() {
        java.util.List<String> missing = new java.util.ArrayList<>();
        if (isBlank(supportPhone)) missing.add("supportPhone");
        if (isBlank(businessEmail)) missing.add("businessEmail");
        if (isBlank(ayushLicenceNo)) missing.add("ayushLicenceNo");
        if (isBlank(senderAddress)) missing.add("senderAddress");
        if (isBlank(aboutUs)) missing.add("aboutUs");
        if (isBlank(returnPolicy)) missing.add("returnPolicy");
        if (isBlank(privacyPolicy)) missing.add("privacyPolicy");
        if (isBlank(termsAndConditions)) missing.add("termsAndConditions");
        if (isBlank(shippingPolicy)) missing.add("shippingPolicy");
        return missing;
    }

    public boolean isReadyToGoLive() {
        return missingForGoLive().isEmpty();
    }

    private static boolean isBlank(String v) {
        return v == null || v.isBlank() || PLACEHOLDER.equals(v);
    }
}
