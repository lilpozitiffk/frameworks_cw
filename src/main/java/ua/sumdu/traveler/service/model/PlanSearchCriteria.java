package ua.sumdu.traveler.service.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PlanSearchCriteria(
        String text,
        LocalDate from,
        LocalDate to,
        BigDecimal maxBudget,
        String currency,
        Timeframe timeframe,
        String owner,
        PlanSort sort) {
    public static PlanSearchCriteria empty() {
        return new PlanSearchCriteria(null, null, null, null, null, Timeframe.ANY, null, PlanSort.UPDATED);
    }

    public Timeframe timeframeOrAny() {
        return timeframe == null ? Timeframe.ANY : timeframe;
    }

    public PlanSort sortOrDefault() {
        return sort == null ? PlanSort.UPDATED : sort;
    }
}
