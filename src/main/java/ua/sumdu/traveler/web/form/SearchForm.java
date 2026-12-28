package ua.sumdu.traveler.web.form;

import org.springframework.format.annotation.DateTimeFormat;
import ua.sumdu.traveler.service.model.PlanSearchCriteria;
import ua.sumdu.traveler.service.model.PlanSort;
import ua.sumdu.traveler.service.model.Timeframe;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SearchForm {
    private String q;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    private BigDecimal maxBudget;

    private String currency;

    private Timeframe timeframe = Timeframe.ANY;

    private PlanSort sort = PlanSort.UPDATED;

    private String owner;

    private int page;

    public PlanSearchCriteria toCriteria() {
        return new PlanSearchCriteria(q, from, to, maxBudget, currency, timeframe, owner, sort);
    }

    public String getQ() {
        return q;
    }

    public void setQ(String q) {
        this.q = q;
    }

    public LocalDate getFrom() {
        return from;
    }

    public void setFrom(LocalDate from) {
        this.from = from;
    }

    public LocalDate getTo() {
        return to;
    }

    public void setTo(LocalDate to) {
        this.to = to;
    }

    public BigDecimal getMaxBudget() {
        return maxBudget;
    }

    public void setMaxBudget(BigDecimal maxBudget) {
        this.maxBudget = maxBudget;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public Timeframe getTimeframe() {
        return timeframe;
    }

    public void setTimeframe(Timeframe timeframe) {
        this.timeframe = timeframe;
    }

    public PlanSort getSort() {
        return sort;
    }

    public void setSort(PlanSort sort) {
        this.sort = sort;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }
}
