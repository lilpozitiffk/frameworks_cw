package ua.sumdu.traveler.service.model;

import java.math.BigDecimal;
import java.util.List;

public record DashboardStats(
        long users,
        long admins,
        long blockedUsers,
        long plans,
        long publicPlans,
        long orphanPlans,
        long locations,
        List<CurrencyStat> byCurrency,
        List<NamedCount> topOwners,
        List<NamedCount> topLocations) {
    public record CurrencyStat(String currency, long plans, BigDecimal totalBudget, BigDecimal averageBudget) {
    }

    public record NamedCount(String name, long count) {
    }
}
