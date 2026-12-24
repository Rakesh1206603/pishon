package in.pishon.shop.domain;

import in.pishon.shop.domain.enums.AdminRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * There is no public registration for these. The first OWNER is created at
 * startup with a randomly generated password printed once to the console.
 */
@Entity
@Table(name = "admin_user")
@Getter
@Setter
@NoArgsConstructor
public class AdminUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    /** BCrypt hash. The plaintext is never stored or logged. */
    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdminRole role = AdminRole.STAFF;

    @Column(nullable = false)
    private boolean active = true;

    /** Forces a change on first login for accounts the owner creates for staff. */
    @Column(nullable = false)
    private boolean mustChangePassword = false;

    private String passwordResetToken;
    private Instant passwordResetExpiresAt;
    private Instant lastLoginAt;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
