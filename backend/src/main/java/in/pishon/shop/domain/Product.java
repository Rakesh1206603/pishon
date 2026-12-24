package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "product")
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** Tamil name, shown when the storefront is switched to ta. */
    private String nameTa;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(length = 4000)
    private String description;

    @Column(length = 4000)
    private String descriptionTa;

    @Column(length = 4000)
    private String usageInstructions;

    @Column(length = 4000)
    private String usageInstructionsTa;

    /** 3004 = ayurvedic medicament, 3305 = cosmetic hair oil. Both 5% GST. */
    @Column(nullable = false)
    private String hsnCode = "3004";

    private String ayushLicenceNo;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_ingredient", joinColumns = @JoinColumn(name = "product_id"))
    private List<Ingredient> ingredients = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("sortOrder ASC")
    private List<ProductImage> images = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ProductVariant> variants = new ArrayList<>();

    /**
     * Blocks publishing until a human confirms the copy makes no claim barred by
     * Schedule J, which lists baldness - so "regrows hair" can never go live.
     */
    @Column(nullable = false)
    private boolean claimsReviewed = false;

    private String claimsReviewedBy;

    @Column(nullable = false)
    private boolean published = false;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean featured = false;

    public void addVariant(ProductVariant v) {
        v.setProduct(this);
        variants.add(v);
    }

    public void addImage(ProductImage i) {
        i.setProduct(this);
        images.add(i);
    }

    /** Never surface a product publicly unless both flags are set. */
    public boolean isVisibleToCustomers() {
        return active && published && claimsReviewed;
    }
}
