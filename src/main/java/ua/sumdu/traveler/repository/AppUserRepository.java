package ua.sumdu.traveler.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ua.sumdu.traveler.domain.AppUser;
import ua.sumdu.traveler.domain.Role;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    long countByRole(Role role);

    long countByEnabledFalse();

    List<AppUser> findAllByOrderByCreatedAtAsc();
}
