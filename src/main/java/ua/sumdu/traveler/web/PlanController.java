package ua.sumdu.traveler.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.service.TravelPlanService;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.model.Viewer;
import ua.sumdu.traveler.web.form.PlanForm;

import java.util.UUID;

@Controller
public class PlanController {
    private final TravelPlanService plans;

    public PlanController(TravelPlanService plans) {
        this.plans = plans;
    }

    @GetMapping("/plans/new")
    public String newForm(Model model) {
        model.addAttribute("form", new PlanForm());
        return "plans/form";
    }

    @PostMapping("/plans")
    public String create(@Valid @ModelAttribute("form") PlanForm form, BindingResult errors, Viewer viewer,
                         RedirectAttributes flash) {
        if (errors.hasErrors()) {
            return "plans/form";
        }
        try {
            TravelPlan plan = plans.create(form.toCommand(), viewer);
            flash.addFlashAttribute("message", "План «" + plan.getTitle() + "» створено. Додайте локації маршруту.");
            return "redirect:/plans/" + plan.getId();
        } catch (BusinessRuleException e) {
            errors.rejectValue(e.getField(), "business", e.getMessage());
            return "plans/form";
        }
    }

    @GetMapping("/plans/{id}/edit")
    public String editForm(@PathVariable UUID id, Viewer viewer, Model model) {
        model.addAttribute("form", PlanForm.from(plans.getForEdit(id, viewer)));
        model.addAttribute("planId", id);
        return "plans/form";
    }

    @PostMapping("/plans/{id}/edit")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute("form") PlanForm form, BindingResult errors,
                         Viewer viewer, Model model, RedirectAttributes flash) {
        model.addAttribute("planId", id);
        if (errors.hasErrors()) {
            return "plans/form";
        }
        try {
            plans.update(id, form.getVersion(), form.toCommand(), viewer);
        } catch (BusinessRuleException e) {
            errors.rejectValue(e.getField(), "business", e.getMessage());
            return "plans/form";
        }
        flash.addFlashAttribute("message", "Зміни збережено.");
        return "redirect:/plans/" + id;
    }

    @PostMapping("/plans/{id}/delete")
    public String delete(@PathVariable UUID id, Viewer viewer, RedirectAttributes flash) {
        plans.delete(id, viewer);
        flash.addFlashAttribute("message", "План видалено разом із локаціями.");
        return viewer.admin() ? "redirect:/admin/plans" : "redirect:/my/plans";
    }

    @PostMapping("/plans/{id}/visibility")
    public String visibility(@PathVariable UUID id, @RequestParam boolean publicPlan, Viewer viewer,
                             RedirectAttributes flash) {
        plans.setVisibility(id, publicPlan, viewer);
        flash.addFlashAttribute("message", publicPlan ? "План опубліковано в каталозі." : "План приховано з каталогу.");
        return "redirect:/plans/" + id;
    }

    @PostMapping("/plans/{id}/copy")
    public String copy(@PathVariable UUID id, Viewer viewer, RedirectAttributes flash) {
        TravelPlan copy = plans.copy(id, viewer);
        flash.addFlashAttribute("message", "Копію плану додано до ваших планів. Вона прихована, поки ви її не опублікуєте.");
        return "redirect:/plans/" + copy.getId();
    }
}
