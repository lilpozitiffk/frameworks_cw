package ua.sumdu.traveler.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import ua.sumdu.traveler.service.TravelPlanService;
import ua.sumdu.traveler.service.model.Viewer;
import ua.sumdu.traveler.web.form.SearchForm;

import java.util.UUID;

@Controller
public class PlanCatalogController {
    private final TravelPlanService plans;

    public PlanCatalogController(TravelPlanService plans) {
        this.plans = plans;
    }

    @GetMapping("/plans")
    public String catalog(@ModelAttribute("filter") SearchForm filter, Model model) {
        model.addAttribute("page", plans.searchPublic(filter.toCriteria(), filter.getPage()));
        model.addAttribute("mode", "public");
        return "plans/list";
    }

    @GetMapping("/my/plans")
    public String myPlans(@ModelAttribute("filter") SearchForm filter, Viewer viewer, Model model) {
        model.addAttribute("page", plans.searchOwn(filter.toCriteria(), viewer, filter.getPage()));
        model.addAttribute("mode", "my");
        return "plans/list";
    }

    @GetMapping("/plans/{id}")
    public String details(@PathVariable UUID id, Viewer viewer, Model model) {
        model.addAttribute("details", plans.details(id, viewer));
        return "plans/details";
    }
}
