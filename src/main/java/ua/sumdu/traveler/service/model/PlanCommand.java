package ua.sumdu.traveler.service.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PlanCommand(
        String title,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal budget,
        String currency,
        boolean publicPlan) {
}
