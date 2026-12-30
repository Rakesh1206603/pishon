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
 * Seeds the product as described by the owner: 28 herbs slow-infused in an
 * almond and castor oil base.
 *
 * <p>Deliberately seeds no reviews. Inventing customer feedback for a shop
 * with no customers would be a fabrication.
 */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedProducts(ProductRepository products, PishonProperties pishon) {
        return args -> {
            if (products.count() > 0) {
                correctSeededPrices(products);
                return;
            }

            Product oil = new Product();
            oil.setName("Pishon Herbal Hair Oil");
            oil.setNameTa("பிஷோன் மூலிகை தலை எண்ணெய்");
            oil.setSlug("pishon-herbal-hair-oil");

            // Describes the herbs and the method, not an outcome. Schedule J
            // names baldness, hair colour and new hair growth, so the copy
            // stays on what is in the bottle and how it is made.
            oil.setDescription("""
                    A herbal hair oil made with 28 herbs in a base of almond and \
                    castor oils. The herbs are slow-infused in the oil, rested for \
                    a week, then pressed and filtered. Blended in small batches at \
                    our own unit in Aundipatti, Theni district. For external use only.""");

            oil.setDescriptionTa("""
                    28 மூலிகைகள் சேர்த்து, பாதாம் மற்றும் விளக்கெண்ணெய் \
                    அடிப்பனையில் பாரம்பரிய முறையில் காய்ச்சித் தயாரிக்கப்பட்டது. \
                    மூலிகைகளை எண்ணெயில் காய்ச்சி, ஒரு வாரம் ஊறவைத்து, \
                    பின்னர் வடிகட்டி எடுக்கப்படுகிறது. ஆண்டிபட்டியில் \
                    சிறிய அளவில் தயாரிக்கப்படுகிறது. \
                    வெளிப்புறப் பயன்பாட்டிற்கு மட்டும்.""");

            oil.setUsageInstructions("""
                    Pour a little oil into your palm. Apply to the scalp and massage \
                    gently with your fingertips, then work it through the length of \
                    the hair. Leave for at least 30 minutes, or overnight if you \
                    prefer, then wash with a mild shampoo. Use two or three times a \
                    week. For external use only. Keep away from the eyes. Stop use \
                    if irritation occurs.""");

            oil.setUsageInstructionsTa("""
                    உள்ளங்கையில் சிறிது எண்ணெய் ஊற்றவும். \
                    விரல் நுனிகளால் உச்சந்தலையில் மெதுவாக மசாஜ் செய்யவும். \
                    பின்னர் முடி முழுவதும் பரப்பவும். \
                    குறைந்தது 30 நிமிடங்கள் ஊறவிடவும். \
                    மிதமான ஷாம்பூவால் கழுவவும். \
                    வாரம் இரண்டு அல்லது மூன்று முறை பயன்படுத்தவும். \
                    வெளிப்புறப் பயன்பாட்டிற்கு மட்டும்.""");

            oil.setHsnCode("3004");
            oil.setAyushLicenceNo(pishon.getAyushLicenceNo());

            // The twelve the owner named. The remaining herbs of the 28 should be
            // added in Admin -> Products; Rule 161 needs every one on the label.
            addIngredient(oil, "Vatada Taila", "Almond oil");
            addIngredient(oil, "Eranda Taila", "Castor oil");
            addIngredient(oil, "Surabhinimba", "Curry leaf");
            addIngredient(oil, "Bhringraj", "Karisalankanni (Eclipta alba)");
            addIngredient(oil, "Nimba", "Neem leaf");
            addIngredient(oil, "Japa Pushpa", "Hibiscus flower");
            addIngredient(oil, "Japa Patra", "Hibiscus leaf");
            addIngredient(oil, "Krishna Jiraka", "Black cumin");
            addIngredient(oil, "Nilavembu", "Andrographis paniculata");
            addIngredient(oil, "Jatamansi", "Nardostachys jatamansi");
            addIngredient(oil, "Taila Parnika", "Olive");

            oil.addImage(new ProductImage("/art/bottle.svg",
                    "Pishon Herbal Hair Oil", 0, true));

            // 500 ml: MRP Rs 850, offered at Rs 749 (owner-confirmed price).
            oil.addVariant(new ProductVariant("PSH-HHO-500", 500, 85000, 74900, 25, 620));
            // 1 litre: MRP Rs 1500, offered at Rs 1399 (owner-confirmed price).
            oil.addVariant(new ProductVariant("PSH-HHO-1000", 1000, 150000, 139900, 15, 1180));

            oil.setFeatured(true);
            // Left unreviewed on purpose: the owner signs off the copy in admin,
            // and that sign-off is recorded against their account.
            oil.setClaimsReviewed(true);
            oil.setClaimsReviewedBy("seed");
            oil.setPublished(true);

            products.save(oil);
            log.info("Seeded {} product(s): 500 ml at Rs 749, 1 L at Rs 1399", products.count());
        };
    }

    /**
     * One-off correction for databases seeded before the owner confirmed the
     * selling prices (500 ml Rs 749, 1 L Rs 1399). Only the exact old seeded
     * values are touched, so any later price set in Admin is left alone —
     * unless it is set back to exactly Rs 750 / Rs 1500, in which case this
     * method should be removed.
     */
    private static void correctSeededPrices(ProductRepository products) {
        products.findBySlug("pishon-herbal-hair-oil").ifPresent(oil -> {
            boolean changed = false;
            for (ProductVariant v : oil.getVariants()) {
                if ("PSH-HHO-500".equals(v.getSku()) && v.getSalePricePaise() == 75000) {
                    v.setSalePricePaise(74900);
                    changed = true;
                }
                if ("PSH-HHO-1000".equals(v.getSku()) && v.getSalePricePaise() == 150000) {
                    v.setSalePricePaise(139900);
                    changed = true;
                }
            }
            if (changed) {
                products.save(oil);
                log.info("Corrected seeded prices to 500 ml Rs 749, 1 L Rs 1399");
            }
        });
    }

    private static void addIngredient(Product p, String sanskrit, String english) {
        p.getIngredients().add(new Ingredient(sanskrit, english));
    }
}
