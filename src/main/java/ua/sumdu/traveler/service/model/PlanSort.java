package ua.sumdu.traveler.service.model;

import org.springframework.data.domain.Sort;

public enum PlanSort {
    UPDATED(Sort.by(Sort.Direction.DESC, "updatedAt")),
    START_DATE(Sort.by(Sort.Direction.ASC, "startDate").and(Sort.by("title"))),
    BUDGET_ASC(Sort.by(Sort.Direction.ASC, "budget").and(Sort.by("title"))),
    BUDGET_DESC(Sort.by(Sort.Direction.DESC, "budget").and(Sort.by("title"))),
    TITLE(Sort.by(Sort.Direction.ASC, "title"));

    private final Sort sort;

    PlanSort(Sort sort) {
        this.sort = sort;
    }

    public Sort toSort() {
        return sort;
    }
}
