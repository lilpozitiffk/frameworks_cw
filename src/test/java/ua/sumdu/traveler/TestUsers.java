package ua.sumdu.traveler;

import ua.sumdu.traveler.domain.AppUser;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.security.AppUserPrincipal;
import ua.sumdu.traveler.service.UserService;
import ua.sumdu.traveler.service.model.Viewer;

import java.util.concurrent.atomic.AtomicInteger;

public final class TestUsers {
    private static final AtomicInteger SEQ = new AtomicInteger();

    private TestUsers() {
    }

    public static AppUser create(UserService users, Role role) {
        String name = role.name().toLowerCase() + "_" + System.nanoTime() % 100000 + "_" + SEQ.incrementAndGet();
        return users.ensureAccount(name, "password123", role);
    }

    public static Viewer viewer(AppUser user) {
        return new AppUserPrincipal(user).toViewer();
    }

    public static AppUserPrincipal principal(AppUser user) {
        return new AppUserPrincipal(user);
    }
}
