package ua.sumdu.traveler.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.traveler.domain.Location;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.repository.LocationRepository;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.exception.NotFoundException;
import ua.sumdu.traveler.service.model.LocationCommand;
import ua.sumdu.traveler.service.model.Viewer;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class LocationService {
    public enum Direction {
        UP,
        DOWN
    }

    private static final Logger log = LoggerFactory.getLogger(LocationService.class);

    private final LocationRepository locations;
    private final TravelPlanService planService;
    private final ZoneId zone;
    private final Counter addedCounter;

    public LocationService(LocationRepository locations, TravelPlanService planService, Clock clock,
                           MeterRegistry meterRegistry) {
        this.locations = locations;
        this.planService = planService;
        this.zone = clock.getZone();
        this.addedCounter = meterRegistry.counter("traveler.locations.added");
    }

    @Transactional(readOnly = true)
    public Location getForEdit(UUID planId, UUID locationId, Viewer viewer) {
        planService.loadModifiable(planId, viewer);
        return load(planId, locationId);
    }

    public Location add(UUID planId, LocationCommand command, Viewer viewer) {
        TravelPlan plan = planService.loadModifiable(planId, viewer);
        validate(command);
        int order = locations.findMaxVisitOrder(planId) + 1;
        Location location = new Location(plan, command.name().trim(), order);
        apply(location, command);
        locations.save(location);
        addedCounter.increment();
        log.info("Location added: plan={}, location='{}', order={}, by={}", planId, location.getName(), order,
                viewer.username());
        return location;
    }

    public void update(UUID planId, UUID locationId, Integer expectedVersion, LocationCommand command,
                       Viewer viewer) {
        planService.loadModifiable(planId, viewer);
        validate(command);
        Location location = load(planId, locationId);
        TravelPlanService.checkVersion(location.getVersion(), expectedVersion, "локацію");
        location.setName(command.name().trim());
        apply(location, command);
        locations.flush();
        log.info("Location updated: plan={}, location={}, by={}", planId, locationId, viewer.username());
    }

    public void delete(UUID planId, UUID locationId, Viewer viewer) {
        planService.loadModifiable(planId, viewer);
        Location removed = load(planId, locationId);
        int removedOrder = removed.getVisitOrder();
        locations.delete(removed);
        for (Location stop : locations.findByPlanIdOrderByVisitOrderAsc(planId)) {
            if (stop.getVisitOrder() > removedOrder) {
                stop.setVisitOrder(stop.getVisitOrder() - 1);
            }
        }
        log.info("Location deleted: plan={}, location='{}', by={}", planId, removed.getName(), viewer.username());
    }

    public void move(UUID planId, UUID locationId, Direction direction, Viewer viewer) {
        planService.loadModifiable(planId, viewer);
        List<Location> route = locations.findByPlanIdOrderByVisitOrderAsc(planId);
        int index = indexOf(route, locationId);
        int target = direction == Direction.UP ? index - 1 : index + 1;
        if (target < 0 || target >= route.size()) {
            return;
        }
        Location current = route.get(index);
        Location neighbour = route.get(target);
        Integer currentOrder = current.getVisitOrder();
        current.setVisitOrder(neighbour.getVisitOrder());
        neighbour.setVisitOrder(currentOrder);
        log.info("Location moved {}: plan={}, location='{}', newOrder={}, by={}", direction, planId,
                current.getName(), current.getVisitOrder(), viewer.username());
    }

    public OffsetDateTime toOffset(LocalDateTime value) {
        return value == null ? null : value.atZone(zone).toOffsetDateTime();
    }

    public LocalDateTime toLocal(OffsetDateTime value) {
        return value == null ? null : value.atZoneSameInstant(zone).toLocalDateTime();
    }

    private Location load(UUID planId, UUID locationId) {
        return locations.findByIdAndPlanId(locationId, planId)
                .orElseThrow(() -> new NotFoundException("Локацію " + locationId + " не знайдено в цьому плані."));
    }

    private static int indexOf(List<Location> route, UUID locationId) {
        for (int i = 0; i < route.size(); i++) {
            if (route.get(i).getId().equals(locationId)) {
                return i;
            }
        }
        throw new NotFoundException("Локацію " + locationId + " не знайдено в цьому плані.");
    }

    private void apply(Location location, LocationCommand command) {
        location.setAddress(blankToNull(command.address()));
        location.setLatitude(command.latitude());
        location.setLongitude(command.longitude());
        location.setArrivalDate(toOffset(command.arrival()));
        location.setDepartureDate(toOffset(command.departure()));
        location.setBudget(command.budget());
        location.setNotes(blankToNull(command.notes()));
    }

    private static void validate(LocationCommand command) {
        if (command.name() == null || command.name().isBlank()) {
            throw new BusinessRuleException("name", "Назва локації обов'язкова.");
        }
        if (command.arrival() != null && command.departure() != null
                && command.departure().isBefore(command.arrival())) {
            throw new BusinessRuleException("departure", "Виїзд не може бути раніше за прибуття.");
        }
        if ((command.latitude() == null) != (command.longitude() == null)) {
            throw new BusinessRuleException("latitude", "Вкажіть обидві координати або жодної.");
        }
        if (command.budget() != null && command.budget().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("budget", "Витрати не можуть бути від'ємними.");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
