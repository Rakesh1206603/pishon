package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "product_image")
@Getter
@Setter
@NoArgsConstructor
public class ProductImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    /** Relative path under the uploads directory, or a Cloudinary URL. */
    @Column(nullable = false)
    private String url;

    private String altText;

    @Column(nullable = false)
    private int sortOrder = 0;

    @Column(nullable = false)
    private boolean primaryImage = false;

    public ProductImage(String url, String altText, int sortOrder, boolean primaryImage) {
        this.url = url;
        this.altText = altText;
        this.sortOrder = sortOrder;
        this.primaryImage = primaryImage;
    }
}
