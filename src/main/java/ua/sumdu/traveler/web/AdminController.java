package ua.sumdu.traveler.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.sumdu.traveler.domain.Role;
import ua.sumdu.traveler.service.StatisticsService;
import ua.sumdu.traveler.service.TravelPlanService;
import ua.sumdu.traveler.service.UserService;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.model.Viewer;
import ua.sumdu.traveler.web.form.SearchForm;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final StatisticsService statistics;
    private final UserService users;
    private final TravelPlanService plans;

    public AdminController(StatisticsService statistics, UserService users, TravelPlanService plans) {
        this.statistics = statistics;
        this.users = users;
        this.plans = plans;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("stats", statistics.dashboard());
        return "admin/dashboard";
    }

    @GetMapping("/plans")
    public String allPlans(@ModelAttribute("filter") SearchForm filter, Model model) {
        model.addAttribute("page", plans.searchAll(filter.toCriteria(), filter.getPage()));
        model.addAttribute("mode", "admin");
        return "plans/list";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", users.listUsers());
        return "admin/users";
    }

    @PostMapping("/users/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam Role role, Viewer viewer,
                             RedirectAttributes flash) {
        try {
            users.changeRole(id, role, viewer);
            flash.addFlashAttribute("message", "Роль змінено. Вона діятиме з наступного входу користувача.");
        } catch (BusinessRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean enabled, Viewer viewer,
                             RedirectAttributes flash) {
        try {
            users.setEnabled(id, enabled, viewer);
            flash.addFlashAttribute("message", enabled ? "Користувача розблоковано." : "Користувача заблоковано.");
        } catch (BusinessRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }
}
