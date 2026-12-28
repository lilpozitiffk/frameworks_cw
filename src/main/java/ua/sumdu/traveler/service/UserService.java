package ua.sumdu.traveler.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.traveler.domain.AppUser;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.repository.AppUserRepository;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.exception.NotFoundException;
import ua.sumdu.traveler.service.model.Viewer;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UserService {
    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Counter registeredCounter;

    public UserService(AppUserRepository users, PasswordEncoder passwordEncoder, MeterRegistry meterRegistry) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.registeredCounter = meterRegistry.counter("traveler.users.registered");
    }

    public AppUser register(String username, String rawPassword) {
        String name = username == null ? "" : username.trim();
        if (users.existsByUsernameIgnoreCase(name)) {
            throw new BusinessRuleException("username", "Такий логін уже зайнятий.");
        }
        AppUser user = users.save(new AppUser(name, passwordEncoder.encode(rawPassword), Role.USER));
        registeredCounter.increment();
        log.info("User registered: {}", name);
        return user;
    }

    public AppUser ensureAccount(String username, String rawPassword, Role role) {
        Optional<AppUser> existing = users.findByUsernameIgnoreCase(username);
        if (existing.isPresent()) {
            return existing.get();
        }
        AppUser user = users.save(new AppUser(username, passwordEncoder.encode(rawPassword), role));
        log.info("Account created at startup: {} ({})", username, role);
        return user;
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findByUsername(String username) {
        return users.findByUsernameIgnoreCase(username);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<AppUser> listUsers() {
        return users.findAllByOrderByCreatedAtAsc();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void changeRole(Long userId, Role role, Viewer admin) {
        AppUser user = load(userId);
        if (user.getId().equals(admin.userId()) && role != Role.ADMIN) {
            throw new BusinessRuleException("role", "Не можна зняти роль адміністратора із самого себе.");
        }
        user.setRole(role);
        log.info("Role changed: user={}, role={}, by={}", user.getUsername(), role, admin.username());
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void setEnabled(Long userId, boolean enabled, Viewer admin) {
        AppUser user = load(userId);
        if (user.getId().equals(admin.userId()) && !enabled) {
            throw new BusinessRuleException("enabled", "Не можна заблокувати власний обліковий запис.");
        }
        user.setEnabled(enabled);
        log.info("Account {}: user={}, by={}", enabled ? "unblocked" : "blocked", user.getUsername(),
                admin.username());
    }

    private AppUser load(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new NotFoundException("Користувача " + userId + " не знайдено."));
    }
}
