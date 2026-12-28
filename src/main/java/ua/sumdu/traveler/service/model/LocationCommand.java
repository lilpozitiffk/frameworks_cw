package ua.sumdu.traveler.service.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LocationCommand(
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        LocalDateTime arrival,
        LocalDateTime departure,
        BigDecimal budget,
        String notes) {
}
