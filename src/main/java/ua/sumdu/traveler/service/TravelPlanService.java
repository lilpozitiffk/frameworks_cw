package ua.sumdu.traveler.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.traveler.domain.AppUser;
import ua.sumdu.traveler.domain.Location;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.repository.AppUserRepository;
import ua.sumdu.traveler.repository.LocationRepository;
import ua.sumdu.traveler.repository.PlanSpecifications;
import ua.sumdu.traveler.repository.TravelPlanRepository;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.exception.ConflictException;
import ua.sumdu.traveler.service.exception.ForbiddenOperationException;
import ua.sumdu.traveler.service.exception.NotFoundException;
import ua.sumdu.traveler.service.model.PlanCommand;
import ua.sumdu.traveler.service.model.PlanDetails;
import ua.sumdu.traveler.service.model.PlanSearchCriteria;
import ua.sumdu.traveler.service.model.Viewer;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TravelPlanService {
    public static final int PAGE_SIZE = 10;

    private static final Logger log = LoggerFactory.getLogger(TravelPlanService.class);

    private final TravelPlanRepository plans;
    private final LocationRepository locations;
    private final AppUserRepository users;
    private final AccessPolicy access;
    private final RouteAnalyzer routeAnalyzer;
    private final Clock clock;
    private final Counter createdCounter;
    private final Counter copiedCounter;
    private final Counter deletedCounter;

    public TravelPlanService(TravelPlanRepository plans, LocationRepository locations, AppUserRepository users,
                             AccessPolicy access, RouteAnalyzer routeAnalyzer, Clock clock,
                             MeterRegistry meterRegistry) {
        this.plans = plans;
        this.locations = locations;
        this.users = users;
        this.access = access;
        this.routeAnalyzer = routeAnalyzer;
        this.clock = clock;
        this.createdCounter = meterRegistry.counter("traveler.plans.changes", "action", "created");
        this.copiedCounter = meterRegistry.counter("traveler.plans.changes", "action", "copied");
        this.deletedCounter = meterRegistry.counter("traveler.plans.changes", "action", "deleted");
    }

    @Transactional(readOnly = true)
    public Page<TravelPlan> searchPublic(PlanSearchCriteria criteria, int page) {
        return search(PlanSpecifications.publicOnly(), criteria, page);
    }

    @Transactional(readOnly = true)
    public Page<TravelPlan> searchOwn(PlanSearchCriteria criteria, Viewer viewer, int page) {
        requireUser(viewer);
        return search(PlanSpecifications.ownedBy(viewer.userId()), criteria, page);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<TravelPlan> searchAll(PlanSearchCriteria criteria, int page) {
        return search(PlanSpecifications.all().and(PlanSpecifications.ownerNameContains(criteria.owner())),
                criteria, page);
    }

    @Transactional(readOnly = true)
    public PlanDetails details(UUID id, Viewer viewer) {
        TravelPlan plan = plans.findWithOwnerById(id).orElseThrow(() -> notFound(id));
        if (!access.canView(plan, viewer)) {
            throw notFound(id);
        }
        List<Location> stops = locations.findByPlanIdOrderByVisitOrderAsc(id);
        return new PlanDetails(plan, stops, routeAnalyzer.analyze(plan, stops),
                access.canModify(plan, viewer), access.canCopy(plan, viewer));
    }

    @Transactional(readOnly = true)
    public TravelPlan getForEdit(UUID id, Viewer viewer) {
        return loadModifiable(id, viewer);
    }

    public TravelPlan create(PlanCommand command, Viewer viewer) {
        requireUser(viewer);
        validate(command);
        AppUser owner = users.getReferenceById(viewer.userId());
        TravelPlan plan = new TravelPlan(owner, command.title().trim());
        apply(plan, command);
        plans.save(plan);
        createdCounter.increment();
        log.info("Plan created: id={}, owner={}, public={}", plan.getId(), viewer.username(), plan.isPublicPlan());
        return plan;
    }

    public void update(UUID id, Integer expectedVersion, PlanCommand command, Viewer viewer) {
        validate(command);
        TravelPlan plan = loadModifiable(id, viewer);
        checkVersion(plan.getVersion(), expectedVersion, "план");
        plan.setTitle(command.title().trim());
        apply(plan, command);
        plans.flush();
        log.info("Plan updated: id={}, by={}, version={}", id, viewer.username(), plan.getVersion());
    }

    public void delete(UUID id, Viewer viewer) {
        TravelPlan plan = loadModifiable(id, viewer);
        plans.delete(plan);
        deletedCounter.increment();
        log.info("Plan deleted: id={}, title='{}', by={}, admin={}", id, plan.getTitle(), viewer.username(),
                viewer.admin());
    }

    public void setVisibility(UUID id, boolean publicPlan, Viewer viewer) {
        TravelPlan plan = loadModifiable(id, viewer);
        plan.setPublicPlan(publicPlan);
        log.info("Plan visibility changed: id={}, public={}, by={}", id, publicPlan, viewer.username());
    }

    public TravelPlan copy(UUID id, Viewer viewer) {
        requireUser(viewer);
        TravelPlan source = plans.findWithOwnerById(id).orElseThrow(() -> notFound(id));
        if (!access.canCopy(source, viewer)) {
            throw notFound(id);
        }
        AppUser owner = users.getReferenceById(viewer.userId());
        TravelPlan copy = new TravelPlan(owner, copyTitle(source.getTitle()));
        copy.setDescription(source.getDescription());
        copy.setStartDate(source.getStartDate());
        copy.setEndDate(source.getEndDate());
        copy.setBudget(source.getBudget());
        copy.setCurrency(source.getCurrency());
        copy.setPublicPlan(false);
        plans.save(copy);
        for (Location stop : locations.findByPlanIdOrderByVisitOrderAsc(id)) {
            Location clone = new Location(copy, stop.getName(), stop.getVisitOrder());
            clone.setAddress(stop.getAddress());
            clone.setLatitude(stop.getLatitude());
            clone.setLongitude(stop.getLongitude());
            clone.setArrivalDate(stop.getArrivalDate());
            clone.setDepartureDate(stop.getDepartureDate());
            clone.setBudget(stop.getBudget());
            clone.setNotes(stop.getNotes());
            locations.save(clone);
        }
        copiedCounter.increment();
        log.info("Plan copied: source={}, copy={}, by={}", id, copy.getId(), viewer.username());
        return copy;
    }

    TravelPlan loadModifiable(UUID id, Viewer viewer) {
        requireUser(viewer);
        TravelPlan plan = plans.findWithOwnerById(id).orElseThrow(() -> notFound(id));
        if (!access.canModify(plan, viewer)) {
            if (access.canView(plan, viewer)) {
                log.warn("Forbidden change attempt: plan={}, user={}", id, viewer.username());
                throw new ForbiddenOperationException("Змінювати цей план може лише його власник або адміністратор.");
            }
            throw notFound(id);
        }
        return plan;
    }

    private Page<TravelPlan> search(Specification<TravelPlan> base, PlanSearchCriteria criteria, int page) {
        LocalDate today = LocalDate.now(clock);
        Specification<TravelPlan> spec = base
                .and(PlanSpecifications.textContains(criteria.text()))
                .and(PlanSpecifications.startsNotBefore(criteria.from()))
                .and(PlanSpecifications.endsNotAfter(criteria.to()))
                .and(PlanSpecifications.budgetAtMost(criteria.maxBudget()))
                .and(PlanSpecifications.currencyIs(criteria.currency()));
        spec = switch (criteria.timeframeOrAny()) {
            case UPCOMING -> spec.and(PlanSpecifications.upcoming(today));
            case ONGOING -> spec.and(PlanSpecifications.ongoing(today));
            case PAST -> spec.and(PlanSpecifications.past(today));
            case ANY -> spec;
        };
        return plans.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE, criteria.sortOrDefault().toSort()));
    }

    private void apply(TravelPlan plan, PlanCommand command) {
        plan.setDescription(blankToNull(command.description()));
        plan.setStartDate(command.startDate());
        plan.setEndDate(command.endDate());
        plan.setBudget(command.budget());
        plan.setCurrency(command.currency() == null ? "USD" : command.currency().trim().toUpperCase());
        plan.setPublicPlan(command.publicPlan());
    }

    private void validate(PlanCommand command) {
        if (command.title() == null || command.title().isBlank()) {
            throw new BusinessRuleException("title", "Назва плану обов'язкова.");
        }
        if (command.startDate() != null && command.endDate() != null
                && command.endDate().isBefore(command.startDate())) {
            throw new BusinessRuleException("endDate", "Дата завершення не може бути раніше за дату початку.");
        }
        if (command.budget() != null && command.budget().signum() < 0) {
            throw new BusinessRuleException("budget", "Бюджет не може бути від'ємним.");
        }
    }

    static void checkVersion(Integer actual, Integer expected, String what) {
        if (expected != null && !expected.equals(actual)) {
            throw new ConflictException("Хтось уже змінив " + what + ", поки ви редагували форму. "
                    + "Відкрийте сторінку ще раз і повторіть зміни.");
        }
    }

    static void requireUser(Viewer viewer) {
        if (viewer == null || viewer.isAnonymous()) {
            throw new ForbiddenOperationException("Потрібно увійти в систему.");
        }
    }

    static NotFoundException notFound(UUID id) {
        return new NotFoundException("План подорожі " + id + " не знайдено.");
    }

    private static String copyTitle(String title) {
        String result = "Копія: " + title;
        return result.length() > 200 ? result.substring(0, 200) : result;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
