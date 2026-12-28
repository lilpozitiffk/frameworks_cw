package ua.sumdu.traveler.web.form;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.service.model.PlanCommand;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PlanForm {
    @NotBlank(message = "Вкажіть назву плану")
    @Size(max = 200, message = "Назва не довша за 200 символів")
    private String title;

    @Size(max = 5000, message = "Опис не довший за 5000 символів")
    private String description;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @DecimalMin(value = "0.00", message = "Бюджет не може бути від'ємним")
    @Digits(integer = 8, fraction = 2, message = "Бюджет: до 8 цифр і 2 знаки після коми")
    private BigDecimal budget;

    @NotBlank(message = "Вкажіть валюту")
    @Pattern(regexp = "[A-Za-z]{3}", message = "Валюта: три латинські літери, наприклад UAH")
    private String currency = "UAH";

    private boolean publicPlan;

    private Integer version;

    public static PlanForm from(TravelPlan plan) {
        PlanForm form = new PlanForm();
        form.title = plan.getTitle();
        form.description = plan.getDescription();
        form.startDate = plan.getStartDate();
        form.endDate = plan.getEndDate();
        form.budget = plan.getBudget();
        form.currency = plan.getCurrency();
        form.publicPlan = plan.isPublicPlan();
        form.version = plan.getVersion();
        return form;
    }

    public PlanCommand toCommand() {
        return new PlanCommand(title, description, startDate, endDate, budget, currency, publicPlan);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public boolean isPublicPlan() {
        return publicPlan;
    }

    public void setPublicPlan(boolean publicPlan) {
        this.publicPlan = publicPlan;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
