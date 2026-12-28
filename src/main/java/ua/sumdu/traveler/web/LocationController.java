package ua.sumdu.traveler.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.sumdu.traveler.domain.Location;
import ua.sumdu.traveler.service.LocationService;
import ua.sumdu.traveler.service.TravelPlanService;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.model.Viewer;
import ua.sumdu.traveler.web.form.LocationForm;

import java.util.UUID;

@Controller
@RequestMapping("/plans/{planId}/locations")
public class LocationController {
    private final LocationService locations;
    private final TravelPlanService plans;

    public LocationController(LocationService locations, TravelPlanService plans) {
        this.locations = locations;
        this.plans = plans;
    }

    @GetMapping("/new")
    public String newForm(@PathVariable UUID planId, Viewer viewer, Model model) {
        model.addAttribute("plan", plans.getForEdit(planId, viewer));
        model.addAttribute("form", new LocationForm());
        return "locations/form";
    }

    @PostMapping
    public String create(@PathVariable UUID planId, @Valid @ModelAttribute("form") LocationForm form,
                         BindingResult errors, Viewer viewer, Model model, RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                Location location = locations.add(planId, form.toCommand(), viewer);
                flash.addFlashAttribute("message", "Локацію «" + location.getName() + "» додано як точку №"
                        + location.getVisitOrder() + ".");
                return "redirect:/plans/" + planId;
            } catch (BusinessRuleException e) {
                errors.rejectValue(e.getField(), "business", e.getMessage());
            }
        }
        model.addAttribute("plan", plans.getForEdit(planId, viewer));
        return "locations/form";
    }

    @GetMapping("/{locationId}/edit")
    public String editForm(@PathVariable UUID planId, @PathVariable UUID locationId, Viewer viewer, Model model) {
        Location location = locations.getForEdit(planId, locationId, viewer);
        LocationForm form = new LocationForm();
        form.setName(location.getName());
        form.setAddress(location.getAddress());
        form.setLatitude(location.getLatitude());
        form.setLongitude(location.getLongitude());
        form.setArrival(locations.toLocal(location.getArrivalDate()));
        form.setDeparture(locations.toLocal(location.getDepartureDate()));
        form.setBudget(location.getBudget());
        form.setNotes(location.getNotes());
        form.setVersion(location.getVersion());
        model.addAttribute("plan", plans.getForEdit(planId, viewer));
        model.addAttribute("form", form);
        model.addAttribute("locationId", locationId);
        return "locations/form";
    }

    @PostMapping("/{locationId}/edit")
    public String update(@PathVariable UUID planId, @PathVariable UUID locationId,
                         @Valid @ModelAttribute("form") LocationForm form, BindingResult errors, Viewer viewer,
                         Model model, RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                locations.update(planId, locationId, form.getVersion(), form.toCommand(), viewer);
                flash.addFlashAttribute("message", "Локацію оновлено.");
                return "redirect:/plans/" + planId;
            } catch (BusinessRuleException e) {
                errors.rejectValue(e.getField(), "business", e.getMessage());
            }
        }
        model.addAttribute("plan", plans.getForEdit(planId, viewer));
        model.addAttribute("locationId", locationId);
        return "locations/form";
    }

    @PostMapping("/{locationId}/delete")
    public String delete(@PathVariable UUID planId, @PathVariable UUID locationId, Viewer viewer,
                         RedirectAttributes flash) {
        locations.delete(planId, locationId, viewer);
        flash.addFlashAttribute("message", "Локацію видалено, порядок маршруту перераховано.");
        return "redirect:/plans/" + planId;
    }

    @PostMapping("/{locationId}/move")
    public String move(@PathVariable UUID planId, @PathVariable UUID locationId,
                       @RequestParam LocationService.Direction direction, Viewer viewer) {
        locations.move(planId, locationId, direction, viewer);
        return "redirect:/plans/" + planId + "#route";
    }
}
