package in.pishon.shop.repo;

import in.pishon.shop.domain.AdminUser;
import in.pishon.shop.domain.enums.AdminRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {

    Optional<AdminUser> findByEmailIgnoreCase(String email);

    Optional<AdminUser> findByPasswordResetToken(String token);

    boolean existsByRole(AdminRole role);
}
