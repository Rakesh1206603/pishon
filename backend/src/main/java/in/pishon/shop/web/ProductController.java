package in.pishon.shop.web;

import in.pishon.shop.domain.BusinessSettings;
import in.pishon.shop.domain.Product;
import in.pishon.shop.repo.ProductRepository;
import in.pishon.shop.repo.BusinessSettingsRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ProductController {

    private final ProductRepository products;
    private final BusinessSettingsRepository settingsRepo;

    public ProductController(ProductRepository products, BusinessSettingsRepository settingsRepo) {
        this.products = products;
        this.settingsRepo = settingsRepo;
    }

    @GetMapping("/api/products")
    public List<ProductView> list() {
        return products.findVisibleToCustomers().stream().map(this::toView).toList();
    }

    @GetMapping("/api/products/featured")
    public List<ProductView> featured() {
        return products.findFeatured().stream().map(this::toView).toList();
    }

    @GetMapping("/api/products/{slug}")
    public ResponseEntity<ProductView> bySlug(@PathVariable String slug) {
        return products.findBySlug(slug)
                .filter(Product::isVisibleToCustomers)
                .map(this::toView)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** Public subset of business settings - what the storefront footer needs. */
    @GetMapping("/api/settings/public")
    public PublicSettings publicSettings() {
        BusinessSettings s = settingsRepo.findById(1L).orElseThrow();
        return new PublicSettings(
                s.getBrandName(), s.getLogoPath(),
                s.getSupportPhone(), s.getWhatsappNumber(), s.getBusinessEmail(),
                s.getAyushLicenceNo(), s.getUdyamNumber(), s.getGstin(),
                s.getBusinessAddressLine1() + ", " + s.getBusinessCity() + ", "
                        + s.getBusinessDistrict() + ", " + s.getBusinessState() + " - " + s.getBusinessPincode(),
                s.getFlatShippingPaise(), s.getFreeShippingAbovePaise(),
                s.isCodEnabled(), s.isUpiManualEnabled(), s.isCashfreeEnabled(),
                s.getAboutUs(), s.getReturnPolicy(), s.getPrivacyPolicy(), s.getTermsAndConditions(), s.getShippingPolicy(),
                s.isReadyToGoLive(), s.missingForGoLive());
    }

    private ProductView toView(Product p) {
        var variants = p.getVariants().stream()
                .filter(v -> v.isActive())
                .map(v -> new VariantView(v.getId(), v.getSku(), v.getPackSizeMl(),
                        v.getMrpPaise(), v.getSalePricePaise(), v.getDiscountPercent(),
                        v.getSellableQty(), v.isLowStock()))
                .toList();

        var ingredients = p.getIngredients().stream()
                .map(i -> new IngredientView(i.getSanskritName(), i.getEnglishName()))
                .toList();

        var images = p.getImages().stream()
                .map(i -> new ImageView(i.getUrl(), i.getAltText(), i.isPrimaryImage()))
                .toList();

        return new ProductView(p.getId(), p.getName(), p.getNameTa(), p.getSlug(),
                p.getDescription(), p.getDescriptionTa(),
                p.getUsageInstructions(), p.getUsageInstructionsTa(),
                p.getHsnCode(), p.getAyushLicenceNo(), ingredients, images, variants);
    }

    public record ProductView(Long id, String name, String nameTa, String slug,
                              String description, String descriptionTa,
                              String usageInstructions, String usageInstructionsTa,
                              String hsnCode, String ayushLicenceNo,
                              List<IngredientView> ingredients, List<ImageView> images,
                              List<VariantView> variants) {
    }

    public record VariantView(Long id, String sku, int packSizeMl, long mrpPaise,
                              long salePricePaise, int discountPercent,
                              int sellableQty, boolean lowStock) {
    }

    public record IngredientView(String sanskritName, String englishName) {
    }

    public record ImageView(String url, String altText, boolean primary) {
    }

    public record PublicSettings(String brandName, String logoPath, String supportPhone,
                                 String whatsappNumber, String businessEmail, String ayushLicenceNo,
                                 String udyamNumber, String gstin, String businessAddress,
                                 long flatShippingPaise, long freeShippingAbovePaise,
                                 boolean codEnabled, boolean upiManualEnabled, boolean cashfreeEnabled,
                                 String aboutUs, String returnPolicy, String privacyPolicy, String termsAndConditions,
                                 String shippingPolicy, boolean readyToGoLive, List<String> missingSettings) {
    }
}
