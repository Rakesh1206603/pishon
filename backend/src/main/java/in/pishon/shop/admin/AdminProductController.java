package in.pishon.shop.admin;

import in.pishon.shop.config.FileStorageService;
import in.pishon.shop.domain.*;
import in.pishon.shop.repo.ProductRepository;
import in.pishon.shop.repo.ProductVariantRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** Owner-only. Enforced in SecurityConfig by path. */
@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final FileStorageService storage;

    public AdminProductController(ProductRepository products, ProductVariantRepository variants,
                                  FileStorageService storage) {
        this.products = products;
        this.variants = variants;
        this.storage = storage;
    }

    @GetMapping
    public List<ProductAdminView> list() {
        return products.findAll().stream().map(ProductAdminView::of).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductAdminView> one(@PathVariable Long id) {
        return products.findById(id).map(ProductAdminView::of)
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Transactional
    public ProductAdminView update(@PathVariable Long id, @Valid @RequestBody ProductUpdate in) {
        Product p = product(id);

        p.setName(in.name());
        p.setNameTa(in.nameTa());
        p.setDescription(in.description());
        p.setDescriptionTa(in.descriptionTa());
        p.setUsageInstructions(in.usageInstructions());
        p.setUsageInstructionsTa(in.usageInstructionsTa());
        p.setHsnCode(in.hsnCode());
        p.setAyushLicenceNo(in.ayushLicenceNo());
        p.setFeatured(in.featured());
        p.setActive(in.active());

        p.getIngredients().clear();
        in.ingredients().forEach(i -> p.getIngredients()
                .add(new Ingredient(i.sanskritName(), i.englishName())));

        // Editing the copy invalidates any previous claims sign-off, so a
        // changed description cannot stay published without a fresh review.
        if (in.resetClaimsReview()) {
            p.setClaimsReviewed(false);
            p.setClaimsReviewedBy(null);
            p.setPublished(false);
        }
        return ProductAdminView.of(p);
    }

    /**
     * The claims gate. Publishing is impossible until someone states that the
     * copy makes no claim barred by Schedule J, which lists baldness.
     */
    @PostMapping("/{id}/claims-review")
    @Transactional
    public ProductAdminView reviewClaims(@PathVariable Long id,
                                         @RequestBody Map<String, Boolean> body,
                                         @AuthenticationPrincipal Jwt jwt) {
        Product p = product(id);
        boolean approved = Boolean.TRUE.equals(body.get("approved"));

        p.setClaimsReviewed(approved);
        p.setClaimsReviewedBy(approved ? jwt.getSubject() : null);
        if (!approved) {
            p.setPublished(false);
        }
        return ProductAdminView.of(p);
    }

    @PostMapping("/{id}/publish")
    @Transactional
    public ProductAdminView publish(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        Product p = product(id);
        boolean publish = Boolean.TRUE.equals(body.get("published"));

        if (publish && !p.isClaimsReviewed()) {
            throw new IllegalStateException(
                    "This product cannot be published until the copy has passed claims review");
        }
        p.setPublished(publish);
        return ProductAdminView.of(p);
    }

    @PutMapping("/variants/{variantId}")
    @Transactional
    public ProductAdminView updateVariant(@PathVariable Long variantId,
                                          @Valid @RequestBody VariantUpdate in) {
        ProductVariant v = variants.findById(variantId)
                .orElseThrow(() -> new IllegalArgumentException("Variant not found"));

        if (in.salePricePaise() > in.mrpPaise()) {
            throw new IllegalStateException("The selling price cannot be above the MRP");
        }
        // Stock on hand must never drop below what is already reserved for
        // orders that have been placed but not yet dispatched.
        if (in.stockOnHand() < v.getReservedQty()) {
            throw new IllegalStateException(
                    "Stock cannot be set below the " + v.getReservedQty() + " units already reserved for open orders");
        }

        v.setMrpPaise(in.mrpPaise());
        v.setSalePricePaise(in.salePricePaise());
        v.setStockOnHand(in.stockOnHand());
        v.setLowStockThreshold(in.lowStockThreshold());
        v.setGrossWeightGrams(in.grossWeightGrams());
        v.setActive(in.active());

        return ProductAdminView.of(v.getProduct());
    }

    @PostMapping("/{id}/image")
    @Transactional
    public ProductAdminView uploadImage(@PathVariable Long id,
                                        @RequestParam("file") MultipartFile file) {
        Product p = product(id);
        String url = storage.store(file, "product-" + id);

        boolean first = p.getImages().isEmpty();
        p.addImage(new ProductImage(url, p.getName(), p.getImages().size(), first));
        return ProductAdminView.of(p);
    }

    @DeleteMapping("/{id}/image/{imageId}")
    @Transactional
    public ProductAdminView deleteImage(@PathVariable Long id, @PathVariable Long imageId) {
        Product p = product(id);
        p.getImages().removeIf(i -> i.getId().equals(imageId));
        return ProductAdminView.of(p);
    }

    private Product product(Long id) {
        return products.findById(id).orElseThrow(() -> new IllegalArgumentException("Product not found"));
    }

    // ---------- DTOs ----------

    public record IngredientIn(String sanskritName, String englishName) {
    }

    public record ProductUpdate(
            @NotBlank String name, String nameTa,
            String description, String descriptionTa,
            String usageInstructions, String usageInstructionsTa,
            @NotBlank String hsnCode, String ayushLicenceNo,
            List<IngredientIn> ingredients,
            boolean featured, boolean active,
            boolean resetClaimsReview) {
    }

    public record VariantUpdate(
            @Min(0) long mrpPaise, @Min(0) long salePricePaise,
            @Min(0) int stockOnHand, @Min(0) int lowStockThreshold,
            @Min(0) int grossWeightGrams, boolean active) {
    }

    public record VariantAdminView(Long id, String sku, int packSizeMl, long mrpPaise,
                                   long salePricePaise, int stockOnHand, int reservedQty,
                                   int sellableQty, int lowStockThreshold, int grossWeightGrams,
                                   boolean active) {
    }

    public record ImageAdminView(Long id, String url, boolean primary) {
    }

    public record ProductAdminView(Long id, String name, String nameTa, String slug,
                                   String description, String descriptionTa,
                                   String usageInstructions, String usageInstructionsTa,
                                   String hsnCode, String ayushLicenceNo,
                                   List<IngredientIn> ingredients,
                                   List<ImageAdminView> images, List<VariantAdminView> variants,
                                   boolean claimsReviewed, String claimsReviewedBy,
                                   boolean published, boolean active, boolean featured,
                                   boolean visibleToCustomers) {

        static ProductAdminView of(Product p) {
            return new ProductAdminView(p.getId(), p.getName(), p.getNameTa(), p.getSlug(),
                    p.getDescription(), p.getDescriptionTa(),
                    p.getUsageInstructions(), p.getUsageInstructionsTa(),
                    p.getHsnCode(), p.getAyushLicenceNo(),
                    p.getIngredients().stream()
                            .map(i -> new IngredientIn(i.getSanskritName(), i.getEnglishName())).toList(),
                    p.getImages().stream()
                            .map(i -> new ImageAdminView(i.getId(), i.getUrl(), i.isPrimaryImage())).toList(),
                    p.getVariants().stream()
                            .map(v -> new VariantAdminView(v.getId(), v.getSku(), v.getPackSizeMl(),
                                    v.getMrpPaise(), v.getSalePricePaise(), v.getStockOnHand(),
                                    v.getReservedQty(), v.getSellableQty(), v.getLowStockThreshold(),
                                    v.getGrossWeightGrams(), v.isActive())).toList(),
                    p.isClaimsReviewed(), p.getClaimsReviewedBy(), p.isPublished(),
                    p.isActive(), p.isFeatured(), p.isVisibleToCustomers());
        }
    }
}
