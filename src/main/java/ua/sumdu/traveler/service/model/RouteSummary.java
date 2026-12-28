package ua.sumdu.traveler.service.model;

import java.math.BigDecimal;
import java.util.List;

public record RouteSummary(
        int stops,
        BigDecimal plannedSpend,
        BigDecimal planBudget,
        BigDecimal remaining,
        Integer budgetUsedPercent,
        boolean overBudget,
        double distanceKm,
        long days,
        List<String> warnings) {
    public boolean hasBudget() {
        return planBudget != null;
    }
}
