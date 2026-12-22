package sk.ukf.pizzeria.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.RegistrationForm;
import sk.ukf.pizzeria.exception.RegistrationException;
import sk.ukf.pizzeria.service.UserService;
import sk.ukf.pizzeria.security.PizzaReturnTarget;

import java.security.Principal;

@Controller
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(@RequestParam(name = "pizza", required = false) String pizza,
                        Model model, Principal principal) {
        model.addAttribute("loginPizzaSlug", PizzaReturnTarget.validSlug(pizza));
        return principal == null ? "auth/login" : "redirect:/";
    }

    @GetMapping("/register")
    public String registrationForm(@RequestParam(name = "pizza", required = false) String pizza,
                                   Model model, Principal principal) {
        model.addAttribute("loginPizzaSlug", PizzaReturnTarget.validSlug(pizza));
        if (principal != null) {
            return "redirect:/";
        }
        model.addAttribute("registrationForm", new RegistrationForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
                           BindingResult bindingResult, RedirectAttributes redirectAttributes,
                           @RequestParam(name = "pizza", required = false) String pizza,
                           Model model, Principal principal) {
        String slug = PizzaReturnTarget.validSlug(pizza);
        model.addAttribute("loginPizzaSlug", slug);
        if (principal != null) {
            return "redirect:/";
        }
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            userService.register(form);

        } catch (RegistrationException ex) {

            bindingResult.rejectValue(
                    ex.getField(),
                    "registration.invalid",
                    ex.getMessage()
            );

            return "auth/register";

        } catch (DataIntegrityViolationException ex) {

            bindingResult.rejectValue(
                    "email",
                    "registration.conflict",
                    "Účet sa nepodarilo vytvoriť. Skontrolujte e-mail."
            );

            return "auth/register";
        }
        redirectAttributes.addFlashAttribute("success", "Registrácia bola úspešná. Teraz sa môžete prihlásiť.");
        if (slug != null) {
            redirectAttributes.addAttribute("pizza", slug);
        }
        return "redirect:/login";
    }
}