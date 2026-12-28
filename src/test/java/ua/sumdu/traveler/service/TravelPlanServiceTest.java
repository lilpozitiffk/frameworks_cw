package ua.sumdu.traveler.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import ua.sumdu.traveler.PostgresTest;
import ua.sumdu.traveler.TestUsers;
import ua.sumdu.traveler.domain.Location;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.exception.ConflictException;
import ua.sumdu.traveler.service.exception.ForbiddenOperationException;
import ua.sumdu.traveler.service.exception.NotFoundException;
import ua.sumdu.traveler.service.model.LocationCommand;
import ua.sumdu.traveler.service.model.PlanCommand;
import ua.sumdu.traveler.service.model.PlanDetails;
import ua.sumdu.traveler.service.model.PlanSearchCriteria;
import ua.sumdu.traveler.service.model.PlanSort;
import ua.sumdu.traveler.service.model.Timeframe;
import ua.sumdu.traveler.service.model.Viewer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@PostgresTest
class TravelPlanServiceTest {
    @Autowired
    TravelPlanService plans;
    @Autowired
    LocationService locations;
    @Autowired
    UserService users;
    @Autowired
    JdbcTemplate jdbc;

    Viewer owner;
    Viewer stranger;
    Viewer admin;

    @BeforeEach
    void setUp() {
        owner = TestUsers.viewer(TestUsers.create(users, Role.USER));
        stranger = TestUsers.viewer(TestUsers.create(users, Role.USER));
        admin = TestUsers.viewer(TestUsers.create(users, Role.ADMIN));
    }

    @Test
    void createsPlanWithOwnerAndVersionOne() {
        TravelPlan plan = plans.create(command("Карпати", false), owner);

        PlanDetails details = plans.details(plan.getId(), owner);
        assertThat(details.plan().getOwnerName()).isEqualTo(owner.username());
        assertThat(details.plan().getVersion()).isEqualTo(1);
        assertThat(details.plan().getCreatedAt()).isNotNull();
        assertThat(details.canModify()).isTrue();
    }

    @Test
    void rejectsEndDateBeforeStartDate() {
        PlanCommand bad = new PlanCommand("X", null, LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 1),
                null, "UAH", false);
        assertThatThrownBy(() -> plans.create(bad, owner))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("endDate");
    }

    @Test
    void privatePlanIsHiddenFromOthersButVisibleToAdmin() {
        UUID id = plans.create(command("Секретний", false), owner).getId();

        assertThatThrownBy(() -> plans.details(id, stranger)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> plans.details(id, Viewer.ANONYMOUS)).isInstanceOf(NotFoundException.class);
        assertThat(plans.details(id, admin).canModify()).isTrue();
    }

    @Test
    void strangerCanReadPublicPlanButCannotChangeIt() {
        UUID id = plans.create(command("Публічний", true), owner).getId();

        PlanDetails seen = plans.details(id, stranger);
        assertThat(seen.canModify()).isFalse();
        assertThat(seen.canCopy()).isTrue();
        assertThatThrownBy(() -> plans.delete(id, stranger)).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> locations.add(id, stop("A"), stranger))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void adminCanDeleteAnyPlanWithItsLocations() {
        UUID id = plans.create(command("Чужий", true), owner).getId();
        locations.add(id, stop("A"), owner);

        plans.delete(id, admin);

        assertThat(jdbc.queryForObject("select count(*) from locations where travel_plan_id = ?", Long.class, id))
                .isZero();
        assertThatThrownBy(() -> plans.details(id, admin)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void staleVersionIsRejected() {
        TravelPlan plan = plans.create(command("Версії", false), owner);
        plans.update(plan.getId(), 1, command("Версії 2", false), owner);

        assertThat(plans.details(plan.getId(), owner).plan().getVersion()).isEqualTo(2);
        assertThatThrownBy(() -> plans.update(plan.getId(), 1, command("Стара форма", false), owner))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void locationsGetSequentialOrderAndCanBeReordered() {
        UUID id = plans.create(command("Маршрут", false), owner).getId();
        Location a = locations.add(id, stop("A"), owner);
        Location b = locations.add(id, stop("B"), owner);
        Location c = locations.add(id, stop("C"), owner);
        assertThat(List.of(a.getVisitOrder(), b.getVisitOrder(), c.getVisitOrder())).containsExactly(1, 2, 3);

        locations.move(id, c.getId(), LocationService.Direction.UP, owner);
        assertThat(names(id)).containsExactly("A", "C", "B");

        locations.move(id, a.getId(), LocationService.Direction.UP, owner);
        assertThat(names(id)).containsExactly("A", "C", "B");

        locations.delete(id, a.getId(), owner);
        assertThat(names(id)).containsExactly("C", "B");
        assertThat(orders(id)).containsExactly(1, 2);
    }

    @Test
    void locationDepartureBeforeArrivalIsRejected() {
        UUID id = plans.create(command("Дати", false), owner).getId();
        LocationCommand bad = new LocationCommand("A", null, null, null,
                LocalDate.of(2027, 5, 2).atTime(10, 0), LocalDate.of(2027, 5, 1).atTime(10, 0), null, null);
        assertThatThrownBy(() -> locations.add(id, bad, owner))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("departure");
    }

    @Test
    void copyCreatesPrivatePlanWithSameRoute() {
        UUID id = plans.create(command("Оригінал", true), owner).getId();
        locations.add(id, stop("A"), owner);
        locations.add(id, stop("B"), owner);

        TravelPlan copy = plans.copy(id, stranger);

        PlanDetails details = plans.details(copy.getId(), stranger);
        assertThat(details.plan().getTitle()).isEqualTo("Копія: Оригінал");
        assertThat(details.plan().isPublicPlan()).isFalse();
        assertThat(details.plan().getOwnerName()).isEqualTo(stranger.username());
        assertThat(details.locations()).extracting(Location::getName).containsExactly("A", "B");
    }

    @Test
    void anonymousCannotCopy() {
        UUID id = plans.create(command("Оригінал", true), owner).getId();
        assertThatThrownBy(() -> plans.copy(id, Viewer.ANONYMOUS)).isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void searchFiltersByTextBudgetAndTimeframe() {
        String tag = "tag" + UUID.randomUUID().toString().substring(0, 8);
        LocalDate future = LocalDate.now().plusYears(1);
        LocalDate past = LocalDate.now().minusYears(1);
        plans.create(new PlanCommand("Дешевий " + tag, null, future, future.plusDays(2),
                new BigDecimal("100"), "UAH", true), owner);
        plans.create(new PlanCommand("Дорогий " + tag, null, future, future.plusDays(2),
                new BigDecimal("9000"), "UAH", true), owner);
        plans.create(new PlanCommand("Минулий " + tag, null, past, past.plusDays(2),
                new BigDecimal("50"), "UAH", true), owner);
        plans.create(new PlanCommand("Приватний " + tag, null, future, future.plusDays(1),
                new BigDecimal("10"), "UAH", false), owner);

        assertThat(titles(new PlanSearchCriteria(tag, null, null, null, null, Timeframe.ANY, null, PlanSort.TITLE)))
                .containsExactly("Дешевий " + tag, "Дорогий " + tag, "Минулий " + tag);
        assertThat(titles(new PlanSearchCriteria(tag.toUpperCase(), null, null, new BigDecimal("500"), "uah",
                Timeframe.UPCOMING, null, PlanSort.TITLE)))
                .containsExactly("Дешевий " + tag);
        assertThat(titles(new PlanSearchCriteria(tag, null, null, null, null, Timeframe.PAST, null, PlanSort.TITLE)))
                .containsExactly("Минулий " + tag);
        assertThat(plans.searchOwn(new PlanSearchCriteria(tag, null, null, null, null, Timeframe.ANY, null,
                PlanSort.BUDGET_ASC), owner, 0).getContent())
                .extracting(TravelPlan::getTitle).first().isEqualTo("Приватний " + tag);
    }

    @Test
    void adminSearchNeedsAdminRole() {
        assertThatThrownBy(() -> plans.searchAll(PlanSearchCriteria.empty(), 0))
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    @WithMockUser(roles = "USER")
    void adminSearchIsDeniedForUser() {
        assertThatThrownBy(() -> plans.searchAll(PlanSearchCriteria.empty(), 0))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSearchSeesPrivatePlansAndFiltersByOwner() {
        String title = "Адмін бачить " + UUID.randomUUID();
        plans.create(command(title, false), owner);
        PlanSearchCriteria criteria = new PlanSearchCriteria(title, null, null, null, null, Timeframe.ANY,
                owner.username(), PlanSort.UPDATED);
        assertThat(plans.searchAll(criteria, 0).getContent()).extracting(TravelPlan::getTitle).containsExactly(title);
    }

    @Test
    void databaseKeepsVisitOrderUniqueWithinPlan() {
        UUID id = plans.create(command("Constraint", false), owner).getId();
        locations.add(id, stop("A"), owner);
        assertThatThrownBy(() -> jdbc.update(
                "insert into locations(travel_plan_id, name, visit_order) values (?, 'dup', 1)", id))
                .hasMessageContaining("unique_plan_order");
    }

    private List<String> titles(PlanSearchCriteria criteria) {
        return plans.searchPublic(criteria, 0).getContent().stream().map(TravelPlan::getTitle).toList();
    }

    private List<String> names(UUID planId) {
        return plans.details(planId, owner).locations().stream().map(Location::getName).toList();
    }

    private List<Integer> orders(UUID planId) {
        return plans.details(planId, owner).locations().stream().map(Location::getVisitOrder).toList();
    }

    private static PlanCommand command(String title, boolean publicPlan) {
        return new PlanCommand(title, "Опис", LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 5),
                new BigDecimal("1000.00"), "UAH", publicPlan);
    }

    private static LocationCommand stop(String name) {
        return new LocationCommand(name, null, null, null, null, null, new BigDecimal("10"), null);
    }
}
