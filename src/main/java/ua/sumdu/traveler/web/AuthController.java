package ua.sumdu.traveler.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.sumdu.traveler.service.UserService;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.web.form.RegisterForm;

@Controller
public class AuthController {
    private final UserService users;

    public AuthController(UserService users) {
        this.users = users;
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult errors,
                           RedirectAttributes flash) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            errors.rejectValue("confirmPassword", "mismatch", "Паролі не збігаються");
        }
        if (errors.hasErrors()) {
            return "auth/register";
        }
        try {
            users.register(form.getUsername(), form.getPassword());
        } catch (BusinessRuleException e) {
            errors.rejectValue(e.getField(), "business", e.getMessage());
            return "auth/register";
        }
        flash.addFlashAttribute("message", "Обліковий запис створено. Увійдіть зі своїм логіном і паролем.");
        return "redirect:/login";
    }
}
