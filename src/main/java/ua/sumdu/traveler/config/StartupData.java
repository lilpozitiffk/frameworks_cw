package ua.sumdu.traveler.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ua.sumdu.traveler.domain.AppUser;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.service.LocationService;
import ua.sumdu.traveler.service.TravelPlanService;
import ua.sumdu.traveler.service.UserService;
import ua.sumdu.traveler.service.model.LocationCommand;
import ua.sumdu.traveler.service.model.PlanCommand;
import ua.sumdu.traveler.service.model.PlanSearchCriteria;
import ua.sumdu.traveler.service.model.Viewer;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class StartupData implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupData.class);

    private final AppProperties properties;
    private final UserService users;
    private final TravelPlanService plans;
    private final LocationService locations;
    private final Clock clock;

    public StartupData(AppProperties properties, UserService users, TravelPlanService plans,
                       LocationService locations, Clock clock) {
        this.properties = properties;
        this.users = users;
        this.plans = plans;
        this.locations = locations;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        users.ensureAccount(properties.admin().username(), properties.admin().password(), Role.ADMIN);
        if (!properties.demoData() || users.findByUsername(properties.demoUser().username()).isPresent()) {
            return;
        }
        AppUser demo = users.ensureAccount(properties.demoUser().username(), properties.demoUser().password(),
                Role.USER);
        Viewer viewer = new Viewer(demo.getId(), demo.getUsername(), false);
        if (plans.searchOwn(PlanSearchCriteria.empty(), viewer, 0).getTotalElements() > 0) {
            return;
        }
        LocalDate start = LocalDate.now(clock).plusDays(30);
        UUID west = plans.create(new PlanCommand("Західна Україна на вихідні",
                "Львів, Карпати й Івано-Франківськ потягом і автобусом.", start, start.plusDays(4),
                new BigDecimal("15000.00"), "UAH", true), viewer).getId();
        stop(west, viewer, "Львів", "площа Ринок, 1", "49.841952", "24.031592", start.atTime(8, 0),
                start.plusDays(1).atTime(18, 0), "5200.00", "Кава, Личаківський цвинтар");
        stop(west, viewer, "Яремче", "водоспад Пробій", "48.458850", "24.556160", start.plusDays(1).atTime(21, 0),
                start.plusDays(3).atTime(10, 0), "6100.00", "Підйом на Маковицю");
        stop(west, viewer, "Івано-Франківськ", "вул. Незалежності, 4", "48.922633", "24.711117",
                start.plusDays(3).atTime(12, 0), start.plusDays(4).atTime(19, 0), "4300.00", null);

        LocalDate summer = LocalDate.now(clock).plusDays(120);
        UUID south = plans.create(new PlanCommand("Одеса і море",
                "Тиждень біля моря з поїздкою до Затоки.", summer, summer.plusDays(6),
                new BigDecimal("700.00"), "EUR", true), viewer).getId();
        stop(south, viewer, "Одеса", "Потьомкінські сходи", "46.488480", "30.741260", summer.atTime(9, 0),
                summer.plusDays(4).atTime(9, 0), "520.00", "Оперний театр");
        stop(south, viewer, "Затока", "пляж Затоки", "46.066667", "30.466667", summer.plusDays(4).atTime(11, 0),
                summer.plusDays(6).atTime(17, 0), "260.00", null);

        LocalDate soon = LocalDate.now(clock).plusDays(10);
        UUID draft = plans.create(new PlanCommand("Чернетка: Київ і Чернігів", "Особистий план, ще не опублікований.",
                soon, soon.plusDays(2), new BigDecimal("6000.00"), "UAH", false), viewer).getId();
        stop(draft, viewer, "Київ", "Софійська площа", "50.452950", "30.514120", soon.atTime(10, 0),
                soon.plusDays(1).atTime(9, 0), "2500.00", null);
        stop(draft, viewer, "Чернігів", "Вал", "51.484100", "31.307800", soon.plusDays(1).atTime(12, 0),
                soon.plusDays(2).atTime(20, 0), "2100.00", null);
        log.info("Demo data created for user {}", demo.getUsername());
    }

    private void stop(UUID planId, Viewer viewer, String name, String address, String lat, String lng,
                      LocalDateTime arrival, LocalDateTime departure, String budget, String notes) {
        locations.add(planId, new LocationCommand(name, address, new BigDecimal(lat), new BigDecimal(lng), arrival,
                departure, new BigDecimal(budget), notes), viewer);
    }
}
