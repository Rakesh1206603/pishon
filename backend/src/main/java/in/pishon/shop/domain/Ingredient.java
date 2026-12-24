package in.pishon.shop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Rule 161 requires the ingredient list in both Sanskrit and English. */
@Embeddable
public class Ingredient {

    @Column(name = "sanskrit_name")
    private String sanskritName;

    @Column(name = "english_name")
    private String englishName;

    protected Ingredient() {
    }

    public Ingredient(String sanskritName, String englishName) {
        this.sanskritName = sanskritName;
        this.englishName = englishName;
    }

    public String getSanskritName() { return sanskritName; }
    public String getEnglishName() { return englishName; }
}
