package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Created implicitly by guest checkout. No account or password is required. */
@Entity
@Table(name = "customer", indexes = @Index(name = "idx_customer_mobile", columnList = "mobile"))
@Getter
@Setter
@NoArgsConstructor
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String mobile;

    private String email;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
