package ua.sumdu.traveler.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import ua.sumdu.traveler.PostgresTest;
import ua.sumdu.traveler.TestUsers;
import ua.sumdu.traveler.domain.AppUser;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.model.Viewer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@PostgresTest
class UserServiceTest {
    @Autowired
    UserService users;
    @Autowired
    PasswordEncoder encoder;

    @Test
    void registersUserWithHashedPassword() {
        AppUser user = users.register("newbie" + System.nanoTime() % 100000, "secret-123");
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.getPasswordHash()).startsWith("$2").isNotEqualTo("secret-123");
        assertThat(encoder.matches("secret-123", user.getPasswordHash())).isTrue();
    }

    @Test
    void usernameIsUniqueIgnoringCase() {
        String name = "Dup" + System.nanoTime() % 100000;
        users.register(name, "secret-123");
        assertThatThrownBy(() -> users.register(name.toLowerCase(), "secret-123"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void startupAdminExists() {
        assertThat(users.findByUsername("root")).get().extracting(AppUser::getRole).isEqualTo(Role.ADMIN);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanBlockAndPromoteOthersButNotHimself() {
        AppUser admin = TestUsers.create(users, Role.ADMIN);
        AppUser user = TestUsers.create(users, Role.USER);
        Viewer me = TestUsers.viewer(admin);

        users.setEnabled(user.getId(), false, me);
        users.changeRole(user.getId(), Role.ADMIN, me);
        AppUser changed = users.findByUsername(user.getUsername()).orElseThrow();
        assertThat(changed.isEnabled()).isFalse();
        assertThat(changed.getRole()).isEqualTo(Role.ADMIN);

        assertThatThrownBy(() -> users.setEnabled(admin.getId(), false, me)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> users.changeRole(admin.getId(), Role.USER, me))
                .isInstanceOf(BusinessRuleException.class);
    }
}
