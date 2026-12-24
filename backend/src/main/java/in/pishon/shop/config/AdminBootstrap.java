package in.pishon.shop.config;

import in.pishon.shop.domain.AdminUser;
import in.pishon.shop.domain.BusinessSettings;
import in.pishon.shop.domain.enums.AdminRole;
import in.pishon.shop.repo.AdminUserRepository;
import in.pishon.shop.repo.BusinessSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;

/**
 * Creates the single OWNER account on first start. The password is random and
 * printed once - there is no shared default, and no public registration route.
 */
@Configuration
public class AdminBootstrap {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final String ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    @Bean
    ApplicationRunner bootstrapOwner(AdminUserRepository users,
                                     BusinessSettingsRepository settingsRepo,
                                     PasswordEncoder encoder,
                                     @Value("${admin.owner-email:owner@pishon.in}") String ownerEmail,
                                     @Value("${admin.owner-password:}") String configuredPassword) {
        return args -> {
            if (settingsRepo.findById(1L).isEmpty()) {
                settingsRepo.save(new BusinessSettings());
                log.info("Created default business settings - complete them before going live");
            }

            if (users.existsByRole(AdminRole.OWNER)) {
                return;
            }

            // A password set via ADMIN_OWNER_PASSWORD survives restarts, which
            // matters while the dev database is in-memory and rebuilt each time.
            boolean generated = configuredPassword == null || configuredPassword.isBlank();
            String password = generated ? randomPassword() : configuredPassword;

            AdminUser owner = new AdminUser();
            owner.setEmail(ownerEmail);
            owner.setDisplayName("Owner");
            owner.setRole(AdminRole.OWNER);
            owner.setPasswordHash(encoder.encode(password));
            owner.setMustChangePassword(generated);
            users.save(owner);

            log.warn("""

                    ===========================================================
                     OWNER ACCOUNT CREATED
                       email    : {}
                       password : {}
                     {}
                    ===========================================================
                    """, ownerEmail, password,
                    generated
                            ? "Randomly generated. Set ADMIN_OWNER_PASSWORD to keep one across restarts."
                            : "Taken from ADMIN_OWNER_PASSWORD. Never use a dev password in production.");
        };
    }

    private static String randomPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
