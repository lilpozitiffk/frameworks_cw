package ua.sumdu.traveler.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;
import ua.sumdu.traveler.service.StatisticsService;

@Component("routeData")
public class RouteDataHealthIndicator implements HealthIndicator {
    private final StatisticsService statistics;

    public RouteDataHealthIndicator(StatisticsService statistics) {
        this.statistics = statistics;
    }

    @Override
    public Health health() {
        long broken = statistics.plansWithOrderGaps();
        Health.Builder builder = broken == 0 ? Health.up() : Health.status("DEGRADED");
        return builder.withDetail("plansWithOrderGaps", broken).build();
    }
}
