package ua.sumdu.traveler.service;

import org.springframework.stereotype.Component;
import ua.sumdu.traveler.domain.Location;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.service.model.RouteSummary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class RouteAnalyzer {
    private static final double EARTH_RADIUS_KM = 6371.0088;

    private final Clock clock;

    public RouteAnalyzer(Clock clock) {
        this.clock = clock;
    }

    public RouteSummary analyze(TravelPlan plan, List<Location> stops) {
        BigDecimal planned = stops.stream()
                .map(Location::getBudget)
                .filter(b -> b != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal budget = plan.getBudget();
        BigDecimal remaining = budget == null ? null : budget.subtract(planned);
        Integer percent = null;
        if (budget != null && budget.signum() > 0) {
            percent = planned.multiply(BigDecimal.valueOf(100)).divide(budget, 0, RoundingMode.HALF_UP).intValue();
        }
        boolean over = remaining != null && remaining.signum() < 0;
        List<String> warnings = new ArrayList<>();
        if (over) {
            warnings.add("Сума витрат за локаціями перевищує бюджет плану на " + remaining.negate().toPlainString()
                    + " " + plan.getCurrency() + ".");
        }
        warnings.addAll(scheduleWarnings(plan, stops));
        long withoutCoordinates = stops.stream().filter(l -> !l.hasCoordinates()).count();
        if (withoutCoordinates > 0 && stops.size() > 1) {
            warnings.add("Локацій без координат: " + withoutCoordinates + ". Вони не враховані у відстані маршруту.");
        }
        return new RouteSummary(stops.size(), planned, budget, remaining, percent, over,
                round(distanceKm(stops)), plan.getDays(), warnings);
    }

    public double distanceKm(List<Location> stops) {
        double total = 0;
        Location previous = null;
        for (Location stop : stops) {
            if (!stop.hasCoordinates()) {
                continue;
            }
            if (previous != null) {
                total += haversine(previous.getLatitude().doubleValue(), previous.getLongitude().doubleValue(),
                        stop.getLatitude().doubleValue(), stop.getLongitude().doubleValue());
            }
            previous = stop;
        }
        return total;
    }

    static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
    }

    private List<String> scheduleWarnings(TravelPlan plan, List<Location> stops) {
        List<String> warnings = new ArrayList<>();
        Location previous = null;
        for (Location stop : stops) {
            LocalDate arrival = stop.getArrivalDate() == null ? null
                    : stop.getArrivalDate().atZoneSameInstant(clock.getZone()).toLocalDate();
            LocalDate departure = stop.getDepartureDate() == null ? null
                    : stop.getDepartureDate().atZoneSameInstant(clock.getZone()).toLocalDate();
            if (plan.getStartDate() != null && arrival != null && arrival.isBefore(plan.getStartDate())) {
                warnings.add("«" + stop.getName() + "»: прибуття раніше за початок подорожі.");
            }
            if (plan.getEndDate() != null && departure != null && departure.isAfter(plan.getEndDate())) {
                warnings.add("«" + stop.getName() + "»: виїзд пізніше за кінець подорожі.");
            }
            if (previous != null && previous.getDepartureDate() != null && stop.getArrivalDate() != null
                    && stop.getArrivalDate().isBefore(previous.getDepartureDate())) {
                warnings.add("«" + stop.getName() + "»: прибуття раніше, ніж виїзд із попередньої точки «"
                        + previous.getName() + "».");
            }
            previous = stop;
        }
        return warnings;
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
