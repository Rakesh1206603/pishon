package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Snapshotted onto the order. If the customer later orders to a different
 * address, the old parcel's label must still show where it actually went.
 */
@Entity
@Table(name = "delivery_address")
@Getter
@Setter
@NoArgsConstructor
public class DeliveryAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private String fullName;
    @Column(nullable = false) private String mobile;
    private String altMobile;
    private String email;

    @Column(nullable = false) private String houseNo;
    private String building;
    @Column(nullable = false) private String street;
    @Column(nullable = false) private String area;
    private String landmark;
    @Column(nullable = false) private String city;
    @Column(nullable = false) private String district;
    @Column(nullable = false) private String state;

    @Column(nullable = false, length = 6)
    private String pincode;

    @Column(length = 500)
    private String deliveryInstructions;

    /** Address block as it should appear on a shipping label. */
    public String asLabelBlock() {
        StringBuilder sb = new StringBuilder();
        sb.append(fullName).append('\n');
        sb.append(houseNo);
        if (building != null && !building.isBlank()) sb.append(", ").append(building);
        sb.append('\n').append(street).append('\n').append(area).append('\n');
        if (landmark != null && !landmark.isBlank()) sb.append(landmarkLine()).append('\n');
        sb.append(city).append(", ").append(district).append('\n');
        sb.append(state).append(" - ").append(pincode);
        return sb.toString();
    }

    /**
     * Customers usually type the preposition themselves ("Near bus stand"), so
     * prepending one unconditionally printed "Near Near bus stand" on labels.
     */
    private String landmarkLine() {
        String value = landmark.trim();
        String lower = value.toLowerCase();
        for (String prefix : new String[]{"near", "opp", "opposite", "behind", "beside",
                                          "next to", "above", "below", "in front of"}) {
            if (lower.startsWith(prefix)) {
                return value;
            }
        }
        return "Near " + value;
    }
}
