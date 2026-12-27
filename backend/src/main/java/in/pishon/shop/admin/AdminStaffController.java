package in.pishon.shop.admin;

import in.pishon.shop.domain.AdminUser;
import in.pishon.shop.domain.enums.AdminRole;
import in.pishon.shop.repo.AdminUserRepository;
import in.pishon.shop.security.AdminAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Staff accounts. Owner-only, enforced in SecurityConfig by path.
 *
 * <p>There is no self-registration anywhere in the system: the owner creates
 * every account, and the generated password is shown once.
 */
@RestController
@RequestMapping("/api/admin/staff")
public class AdminStaffController {

    private static final Logger log = LoggerFactory.getLogger(AdminStaffController.class);
    private static final String ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private final AdminUserRepository users;
    private final PasswordEncoder encoder;

    public AdminStaffController(AdminUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping
    public List<StaffView> list() {
        return users.findAll().stream()
                .sorted(Comparator.comparing(AdminUser::getId))
                .map(StaffView::of)
                .toList();
    }

    /**
     * Creates a STAFF account with a generated password, returned once and
     * never retrievable again. Staff can pack parcels and see the addresses
     * they need for that; they cannot touch settings, pricing or reports.
     */
    @PostMapping
    @Transactional
    public CreatedStaff create(@Valid @RequestBody StaffInput in) {
        String email = in.email().trim().toLowerCase();

        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalStateException("An account already exists for " + email);
        }

        String password = randomPassword();

        AdminUser staff = new AdminUser();
        staff.setEmail(email);
        staff.setDisplayName(in.displayName().trim());
        staff.setRole(AdminRole.STAFF);
        staff.setPasswordHash(encoder.encode(password));
        // They must set their own on first sign-in; the owner never keeps it.
        staff.setMustChangePassword(true);
        users.save(staff);

        log.info("Staff account created for {}", email);
        return new CreatedStaff(StaffView.of(staff), password);
    }

    @PostMapping("/{id}/active")
    @Transactional
    public StaffView setActive(@PathVariable Long id, @RequestBody ActiveInput in,
                               @AuthenticationPrincipal Jwt jwt) {
        AdminUser user = user(id);
        guardSelf(user, jwt, "deactivate your own account");

        if (user.getRole() == AdminRole.OWNER) {
            throw new IllegalStateException("The owner account cannot be deactivated");
        }
        user.setActive(in.active());
        return StaffView.of(user);
    }

    /** Issues a fresh password for a staff member who has forgotten theirs. */
    @PostMapping("/{id}/reset-password")
    @Transactional
    public CreatedStaff resetPassword(@PathVariable Long id,
                                      @AuthenticationPrincipal Jwt jwt) {
        AdminUser user = user(id);
        guardSelf(user, jwt, "reset your own password here - use Change password instead");

        String password = randomPassword();
        user.setPasswordHash(encoder.encode(password));
        user.setMustChangePassword(true);

        log.info("Password reset for {}", user.getEmail());
        return new CreatedStaff(StaffView.of(user), password);
    }

    private AdminUser user(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    /** Stops the owner locking themselves out of their own dashboard. */
    private void guardSelf(AdminUser target, Jwt jwt, String what) {
        if (target.getEmail().equalsIgnoreCase(jwt.getSubject())) {
            throw new IllegalStateException("You cannot " + what);
        }
    }

    private static String randomPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(14);
        for (int i = 0; i < 14; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    public record StaffInput(@NotBlank String displayName, @Email @NotBlank String email) {
    }

    public record ActiveInput(boolean active) {
    }

    public record StaffView(Long id, String email, String displayName, String role,
                            boolean active, boolean mustChangePassword,
                            Instant lastLoginAt, Instant createdAt) {

        static StaffView of(AdminUser u) {
            return new StaffView(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole().name(),
                    u.isActive(), u.isMustChangePassword(), u.getLastLoginAt(), u.getCreatedAt());
        }
    }

    /** The password appears in this response only. It is never stored in clear. */
    public record CreatedStaff(StaffView staff, String temporaryPassword) {
    }
}
