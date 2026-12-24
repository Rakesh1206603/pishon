package in.pishon.shop.config;

import in.pishon.shop.domain.Ingredient;
import in.pishon.shop.domain.Product;
import in.pishon.shop.domain.ProductImage;
import in.pishon.shop.domain.ProductVariant;
import in.pishon.shop.repo.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Seeds the single 500 ml product. Deliberately seeds no reviews: inventing
 * customer feedback for a brand with no customers would be a fabrication.
 */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedProducts(ProductRepository products, PishonProperties pishon) {
        return args -> {
            if (products.count() > 0) {
                return;
            }

            Product oil = new Product();
            oil.setName("Pishon Herbal Hair Oil");
            oil.setNameTa("பிஷோன் மூலிகை தலை எண்ணெய்");
            oil.setSlug("pishon-herbal-hair-oil");

            // Describes what the ingredients are traditionally used for. Makes no
            // claim to treat or cure: Schedule J lists baldness, so any promise of
            // regrowth would be unlawful on a product label or page.
            oil.setDescription("""
                    A herbal hair oil blended in a coconut and almond oil base with \
                    rosemary, curry leaf and hibiscus. Traditionally used in Indian \
                    households for regular hair and scalp care. For external use only.""");
            oil.setDescriptionTa("""
                    தென்னை மற்றும் பாதாம் எண்ணெய் அடிப்பனையில் \
                    தயாரிக்கப்பட்ட மூலிகை தலை எண்ணெய். வெளிப்புற பயன்பாட்டிற்கு மட்டும்.""");

            oil.setUsageInstructions("""
                    Apply a small quantity to the scalp and hair. Massage gently with \
                    the fingertips. Leave for at least 30 minutes, or overnight if \
                    preferred, then wash off with a mild shampoo. Use two or three \
                    times a week. For external use only. Keep away from the eyes. \
                    Stop use if irritation occurs.""");

            oil.setHsnCode("3004");
            oil.setAyushLicenceNo(pishon.getAyushLicenceNo());

            oil.getIngredients().add(new Ingredient("Narikela Taila", "Coconut oil"));
            oil.getIngredients().add(new Ingredient("Vatada Taila", "Almond oil"));
            oil.getIngredients().add(new Ingredient("Rosmarinus officinalis", "Rosemary extract"));
            oil.getIngredients().add(new Ingredient("Surabhinimba", "Curry leaves"));
            oil.getIngredients().add(new Ingredient("Japa", "Hibiscus"));

            // Placeholder until real product photography is uploaded in admin.
            oil.addImage(new ProductImage("/brand/product-placeholder.svg",
                    "Pishon Herbal Hair Oil 500 ml", 0, true));

            // 500 ml filled glass bottle, roughly 620 g gross with packaging.
            oil.addVariant(new ProductVariant("PSH-HHO-500", 500, 79900, 64900, 25, 620));

            oil.setFeatured(true);
            oil.setClaimsReviewed(true);
            oil.setClaimsReviewedBy("seed");
            oil.setPublished(true);

            products.save(oil);
            log.info("Seeded {} product(s)", products.count());
        };
    }
}
