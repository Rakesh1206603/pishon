package in.pishon.shop.security;

import in.pishon.shop.domain.AdminUser;
import in.pishon.shop.repo.AdminUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;

@Service
public class AdminAuthService {

    private static final Logger log = LoggerFactory.getLogger(AdminAuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AdminUserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public AdminAuthService(AdminUserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    @Transactional
    public LoginResult login(String email, String rawPassword) {
        AdminUser user = users.findByEmailIgnoreCase(email)
                // Same message either way, so the response cannot be used to
                // discover which email addresses exist.
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!user.isActive() || !encoder.matches(rawPassword, user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        user.setLastLoginAt(Instant.now());
        return new LoginResult(tokens.issue(user), tokens.ttlSeconds(),
                user.getEmail(), user.getDisplayName(), user.getRole().name(), user.isMustChangePassword());
    }

    @Transactional
    public void changePassword(String email, String currentPassword, String newPassword) {
        AdminUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Unknown account"));

        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        requireStrong(newPassword);

        user.setPasswordHash(encoder.encode(newPassword));
        user.setMustChangePassword(false);
    }

    /**
     * Always reports success, so the endpoint cannot be used to enumerate
     * accounts. The token is only produced when the account genuinely exists.
     */
    @Transactional
    public Optional<String> beginPasswordReset(String email) {
        return users.findByEmailIgnoreCase(email).map(user -> {
            String token = randomToken();
            user.setPasswordResetToken(token);
            user.setPasswordResetExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
            log.info("Password reset requested for {}", user.getEmail());
            return token;
        });
    }

    @Transactional
    public void completePasswordReset(String token, String newPassword) {
        AdminUser user = users.findByPasswordResetToken(token)
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired reset link"));

        if (user.getPasswordResetExpiresAt() == null
                || user.getPasswordResetExpiresAt().isBefore(Instant.now())) {
            throw new BadCredentialsException("Invalid or expired reset link");
        }
        requireStrong(newPassword);

        user.setPasswordHash(encoder.encode(newPassword));
        user.setPasswordResetToken(null);
        user.setPasswordResetExpiresAt(null);
        user.setMustChangePassword(false);
    }

    private void requireStrong(String password) {
        if (password == null || password.length() < 10) {
            throw new IllegalArgumentException("Password must be at least 10 characters");
        }
    }

    public static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record LoginResult(String token, long expiresInSeconds, String email,
                              String displayName, String role, boolean mustChangePassword) {
    }
}
