package ua.sumdu.traveler.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.repository.AppUserRepository;
import ua.sumdu.traveler.repository.LocationRepository;
import ua.sumdu.traveler.repository.TravelPlanRepository;
import ua.sumdu.traveler.service.model.DashboardStats;
import ua.sumdu.traveler.service.model.DashboardStats.CurrencyStat;
import ua.sumdu.traveler.service.model.DashboardStats.NamedCount;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class StatisticsService {
    private final AppUserRepository users;
    private final TravelPlanRepository plans;
    private final LocationRepository locations;

    public StatisticsService(AppUserRepository users, TravelPlanRepository plans, LocationRepository locations) {
        this.users = users;
        this.plans = plans;
        this.locations = locations;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public DashboardStats dashboard() {
        List<CurrencyStat> byCurrency = plans.budgetByCurrency().stream()
                .map(r -> new CurrencyStat(r[0] == null ? "—" : (String) r[0], ((Number) r[1]).longValue(),
                        money(r[2]), money(r[3])))
                .toList();
        List<NamedCount> topOwners = plans.plansPerOwner().stream().limit(5)
                .map(r -> new NamedCount((String) r[0], ((Number) r[1]).longValue()))
                .toList();
        List<NamedCount> topLocations = locations.popularLocationNames(PageRequest.of(0, 5)).stream()
                .map(r -> new NamedCount((String) r[0], ((Number) r[1]).longValue()))
                .toList();
        return new DashboardStats(users.count(), users.countByRole(Role.ADMIN), users.countByEnabledFalse(),
                plans.count(), plans.countPublic(), plans.countByOwnerIsNull(), locations.count(),
                byCurrency, topOwners, topLocations);
    }

    public Map<String, Object> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("users", users.count());
        data.put("plans", plans.count());
        data.put("publicPlans", plans.countPublic());
        data.put("locations", locations.count());
        return data;
    }

    public long plansWithOrderGaps() {
        return locations.countPlansWithOrderGaps();
    }

    private static BigDecimal money(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal number = value instanceof BigDecimal b ? b : new BigDecimal(value.toString());
        return number.setScale(2, RoundingMode.HALF_UP);
    }
}
