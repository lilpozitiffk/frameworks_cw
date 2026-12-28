package ua.sumdu.traveler.repository;

import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import ua.sumdu.traveler.domain.TravelPlan;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class PlanSpecifications {
    private PlanSpecifications() {
    }

    public static Specification<TravelPlan> all() {
        return (root, query, cb) -> cb.conjunction();
    }

    public static Specification<TravelPlan> publicOnly() {
        return (root, query, cb) -> cb.isTrue(root.get("isPublic"));
    }

    public static Specification<TravelPlan> ownedBy(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("owner").get("id"), userId);
    }

    public static Specification<TravelPlan> ownerNameContains(String owner) {
        if (owner == null || owner.isBlank()) {
            return null;
        }
        String pattern = "%" + owner.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.join("owner", JoinType.LEFT).get("username")), pattern);
    }

    public static Specification<TravelPlan> textContains(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String pattern = "%" + text.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern),
                cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern));
    }

    public static Specification<TravelPlan> startsNotBefore(LocalDate from) {
        if (from == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startDate"), from);
    }

    public static Specification<TravelPlan> endsNotAfter(LocalDate to) {
        if (to == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("endDate"), to);
    }

    public static Specification<TravelPlan> budgetAtMost(BigDecimal maxBudget) {
        if (maxBudget == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("budget"), maxBudget);
    }

    public static Specification<TravelPlan> currencyIs(String currency) {
        if (currency == null || currency.isBlank()) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("currency"), currency.trim().toUpperCase());
    }

    public static Specification<TravelPlan> upcoming(LocalDate today) {
        return (root, query, cb) -> cb.greaterThan(root.get("startDate"), today);
    }

    public static Specification<TravelPlan> ongoing(LocalDate today) {
        return (root, query, cb) -> cb.and(
                cb.lessThanOrEqualTo(root.get("startDate"), today),
                cb.greaterThanOrEqualTo(root.get("endDate"), today));
    }

    public static Specification<TravelPlan> past(LocalDate today) {
        return (root, query, cb) -> cb.lessThan(root.get("endDate"), today);
    }
}
