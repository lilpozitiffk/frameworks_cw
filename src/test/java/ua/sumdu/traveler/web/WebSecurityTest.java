package ua.sumdu.traveler.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ua.sumdu.traveler.PostgresTest;
import ua.sumdu.traveler.TestUsers;
import ua.sumdu.traveler.domain.AppUser;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.service.TravelPlanService;
import ua.sumdu.traveler.service.UserService;
import ua.sumdu.traveler.service.model.PlanCommand;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@PostgresTest
@AutoConfigureMockMvc
class WebSecurityTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    UserService users;
    @Autowired
    TravelPlanService plans;

    AppUser owner;
    AppUser other;
    AppUser admin;
    UUID publicPlan;
    UUID privatePlan;

    @BeforeEach
    void setUp() {
        owner = TestUsers.create(users, Role.USER);
        other = TestUsers.create(users, Role.USER);
        admin = TestUsers.create(users, Role.ADMIN);
        publicPlan = plans.create(command("Відкритий маршрут", true), TestUsers.viewer(owner)).getId();
        privatePlan = plans.create(command("Закритий маршрут", false), TestUsers.viewer(owner)).getId();
    }

    @Test
    void guestSeesCatalogAndPublicPlan() throws Exception {
        mvc.perform(get("/plans")).andExpect(status().isOk()).andExpect(view().name("plans/list"))
                .andExpect(content().string(containsString("Відкритий маршрут")))
                .andExpect(content().string(not(containsString("Закритий маршрут"))));
        mvc.perform(get("/plans/" + publicPlan)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Редагувати план"))));
        mvc.perform(get("/")).andExpect(redirectedUrl("/plans"));
    }

    @Test
    void privatePlanIsNotFoundForGuestAndOtherUser() throws Exception {
        mvc.perform(get("/plans/" + privatePlan)).andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
        mvc.perform(get("/plans/" + privatePlan).with(user(TestUsers.principal(other))))
                .andExpect(status().isNotFound());
        mvc.perform(get("/plans/" + privatePlan).with(user(TestUsers.principal(owner))))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Редагувати план")));
    }

    @Test
    void guestIsSentToLoginForPrivateArea() throws Exception {
        mvc.perform(get("/my/plans").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/plans/new").accept(MediaType.TEXT_HTML)).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void userCannotOpenAdminPages() throws Exception {
        mvc.perform(get("/admin").with(user(TestUsers.principal(owner)))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").with(user(TestUsers.principal(owner)))).andExpect(status().isForbidden());
    }

    @Test
    void adminSeesDashboardUsersAndAllPlans() throws Exception {
        mvc.perform(get("/admin").with(user(TestUsers.principal(admin)))).andExpect(status().isOk())
                .andExpect(model().attributeExists("stats"));
        mvc.perform(get("/admin/users").with(user(TestUsers.principal(admin)))).andExpect(status().isOk())
                .andExpect(content().string(containsString(owner.getUsername())));
        mvc.perform(get("/admin/plans").param("owner", owner.getUsername()).with(user(TestUsers.principal(admin))))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Закритий маршрут")));
    }

    @Test
    void otherUserGetsForbiddenWhenChangingPublicPlan() throws Exception {
        mvc.perform(post("/plans/" + publicPlan + "/delete").with(csrf()).with(user(TestUsers.principal(other))))
                .andExpect(status().isForbidden()).andExpect(view().name("error/403"));
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/plans/" + publicPlan + "/delete").with(user(TestUsers.principal(owner))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createPlanFormShowsValidationErrors() throws Exception {
        mvc.perform(post("/plans").with(csrf()).with(user(TestUsers.principal(owner)))
                        .param("title", "")
                        .param("currency", "UAHH")
                        .param("budget", "-5"))
                .andExpect(status().isOk()).andExpect(view().name("plans/form"))
                .andExpect(model().attributeHasFieldErrors("form", "title", "currency", "budget"));
        mvc.perform(post("/plans").with(csrf()).with(user(TestUsers.principal(owner)))
                        .param("title", "Дати навпаки").param("currency", "UAH")
                        .param("startDate", "2027-05-10").param("endDate", "2027-05-01"))
                .andExpect(view().name("plans/form"))
                .andExpect(model().attributeHasFieldErrors("form", "endDate"));
    }

    @Test
    void ownerCreatesPlanAndAddsLocation() throws Exception {
        String location = mvc.perform(post("/plans").with(csrf()).with(user(TestUsers.principal(owner)))
                        .param("title", "Новий з форми").param("currency", "eur").param("budget", "300"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        mvc.perform(post(location + "/locations").with(csrf()).with(user(TestUsers.principal(owner)))
                        .param("name", "Рим").param("latitude", "41.9028").param("longitude", "12.4964")
                        .param("arrival", "2027-05-01T10:00").param("departure", "2027-05-03T12:00")
                        .param("budget", "120.50"))
                .andExpect(redirectedUrl(location));
        mvc.perform(get(location).with(user(TestUsers.principal(owner))))
                .andExpect(content().string(containsString("Рим")))
                .andExpect(content().string(containsString("EUR")))
                .andExpect(content().string(containsString("01.05.2027 10:00")));
    }

    @Test
    void staleEditFormGivesConflictPage() throws Exception {
        TravelPlan plan = plans.create(command("Конфлікт", false), TestUsers.viewer(owner));
        plans.update(plan.getId(), 1, command("Конфлікт 2", false), TestUsers.viewer(owner));
        mvc.perform(post("/plans/" + plan.getId() + "/edit").with(csrf()).with(user(TestUsers.principal(owner)))
                        .param("title", "Стара форма").param("currency", "UAH").param("version", "1"))
                .andExpect(status().isConflict()).andExpect(view().name("error/409"));
    }

    @Test
    void registrationValidatesAndCreatesAccount() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", "ab").param("password", "short")
                        .param("confirmPassword", "other"))
                .andExpect(view().name("auth/register"))
                .andExpect(model().attributeHasFieldErrors("form", "username", "password", "confirmPassword"));
        String name = "reg" + System.nanoTime() % 100000;
        mvc.perform(post("/register").with(csrf()).param("username", name).param("password", "long-password")
                        .param("confirmPassword", "long-password"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/register").with(csrf()).param("username", name).param("password", "long-password")
                        .param("confirmPassword", "long-password"))
                .andExpect(model().attributeHasFieldErrors("form", "username"));
    }

    @Test
    void badPathsGiveFriendlyErrors() throws Exception {
        mvc.perform(get("/plans/" + UUID.randomUUID())).andExpect(status().isNotFound());
        mvc.perform(get("/plans/not-a-uuid").with(user(TestUsers.principal(owner))))
                .andExpect(status().isBadRequest()).andExpect(view().name("error/400"));
    }

    @Test
    void actuatorIsPublicOnlyForHealthAndInfo() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"UP\"")))
                .andExpect(content().string(not(containsString("plansWithOrderGaps"))));
        mvc.perform(get("/actuator/info")).andExpect(status().isOk())
                .andExpect(content().string(containsString("traveler")));
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics").with(user(TestUsers.principal(owner)))).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics/traveler.plans.changes").with(user(TestUsers.principal(admin))))
                .andExpect(status().isOk()).andExpect(content().string(containsString("created")));
        mvc.perform(get("/actuator/health").with(user(TestUsers.principal(admin))))
                .andExpect(content().string(containsString("plansWithOrderGaps")));
        mvc.perform(get("/actuator/flyway").with(httpBasic("root", "root-password")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("users and owners")));
    }

    private static PlanCommand command(String title, boolean publicPlan) {
        return new PlanCommand(title, null, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 3),
                new BigDecimal("500"), "UAH", publicPlan);
    }
}
