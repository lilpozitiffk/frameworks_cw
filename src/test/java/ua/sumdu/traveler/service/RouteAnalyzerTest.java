package ua.sumdu.traveler.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.traveler.domain.Location;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.service.model.RouteSummary;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class RouteAnalyzerTest {
    private final RouteAnalyzer analyzer = new RouteAnalyzer(Clock.system(ZoneId.of("Europe/Kyiv")));

    @Test
    void haversineKyivLvivIsAbout470Km() {
        double km = RouteAnalyzer.haversine(50.4501, 30.5234, 49.8397, 24.0297);
        assertThat(km).isCloseTo(469, within(5.0));
    }

    @Test
    void countsBudgetDistanceAndDays() {
        TravelPlan plan = plan(new BigDecimal("1000"));
        Location kyiv = stop(plan, "Kyiv", 1, "50.4501", "30.5234", "300");
        Location lviv = stop(plan, "Lviv", 2, "49.8397", "24.0297", "200");

        RouteSummary s = analyzer.analyze(plan, List.of(kyiv, lviv));

        assertThat(s.stops()).isEqualTo(2);
        assertThat(s.plannedSpend()).isEqualByComparingTo("500");
        assertThat(s.remaining()).isEqualByComparingTo("500");
        assertThat(s.budgetUsedPercent()).isEqualTo(50);
        assertThat(s.overBudget()).isFalse();
        assertThat(s.distanceKm()).isBetween(460.0, 480.0);
        assertThat(s.days()).isEqualTo(3);
        assertThat(s.warnings()).isEmpty();
    }

    @Test
    void warnsWhenOverBudgetAndScheduleOverlaps() {
        TravelPlan plan = plan(new BigDecimal("100"));
        Location a = stop(plan, "A", 1, null, null, "80");
        a.setArrivalDate(OffsetDateTime.of(2027, 5, 1, 10, 0, 0, 0, ZoneOffset.UTC));
        a.setDepartureDate(OffsetDateTime.of(2027, 5, 2, 18, 0, 0, 0, ZoneOffset.UTC));
        Location b = stop(plan, "B", 2, null, null, "50");
        b.setArrivalDate(OffsetDateTime.of(2027, 5, 2, 9, 0, 0, 0, ZoneOffset.UTC));
        b.setDepartureDate(OffsetDateTime.of(2027, 5, 9, 9, 0, 0, 0, ZoneOffset.UTC));

        RouteSummary s = analyzer.analyze(plan, List.of(a, b));

        assertThat(s.overBudget()).isTrue();
        assertThat(s.remaining()).isEqualByComparingTo("-30");
        assertThat(s.warnings()).anyMatch(w -> w.contains("перевищує бюджет"))
                .anyMatch(w -> w.contains("«B»: прибуття раніше, ніж виїзд"))
                .anyMatch(w -> w.contains("«B»: виїзд пізніше за кінець"))
                .anyMatch(w -> w.contains("без координат"));
    }

    @Test
    void planWithoutBudgetHasNoRemaining() {
        TravelPlan plan = plan(null);
        RouteSummary s = analyzer.analyze(plan, List.of());
        assertThat(s.hasBudget()).isFalse();
        assertThat(s.remaining()).isNull();
        assertThat(s.budgetUsedPercent()).isNull();
        assertThat(s.distanceKm()).isZero();
    }

    private static TravelPlan plan(BigDecimal budget) {
        TravelPlan plan = new TravelPlan(null, "Trip");
        plan.setStartDate(LocalDate.of(2027, 5, 1));
        plan.setEndDate(LocalDate.of(2027, 5, 3));
        plan.setBudget(budget);
        plan.setCurrency("UAH");
        return plan;
    }

    private static Location stop(TravelPlan plan, String name, int order, String lat, String lng, String budget) {
        Location l = new Location(plan, name, order);
        l.setLatitude(lat == null ? null : new BigDecimal(lat));
        l.setLongitude(lng == null ? null : new BigDecimal(lng));
        l.setBudget(new BigDecimal(budget));
        return l;
    }
}
