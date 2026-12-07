package sk.ukf.pizzeria.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.ChangePasswordForm;
import sk.ukf.pizzeria.dto.ProfileForm;
import sk.ukf.pizzeria.exception.ProfileException;
import sk.ukf.pizzeria.service.UserService;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @InitBinder("profileForm")
    public void bindProfileForm(WebDataBinder binder) {
        binder.setAllowedFields("firstName", "lastName", "phone");
    }

    @ModelAttribute("customerSignedIn")
    public boolean customerSignedIn(HttpServletRequest request) {
        return request.isUserInRole("CUSTOMER");
    }

    @GetMapping
    public String profile(Model model) {
        model.addAttribute("profileForm", userService.getProfile());
        model.addAttribute("profileEmail", userService.getProfileEmail());
        return "profile/index";
    }

    @PostMapping
    public String updateProfile(
            @Valid @ModelAttribute("profileForm") ProfileForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("profileEmail", userService.getProfileEmail());
            return "profile/index";
        }

        userService.updateProfile(form);
        redirectAttributes.addFlashAttribute("success", "Profil bol úspešne upravený.");
        return "redirect:/profile";
    }

    @GetMapping("/password")
    public String passwordForm(Model model) {
        model.addAttribute("changePasswordForm", new ChangePasswordForm());
        return "profile/password";
    }

    @PostMapping("/password")
    public String changePassword(
            @Valid @ModelAttribute("changePasswordForm") ChangePasswordForm form,
            BindingResult bindingResult,
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {

        if (bindingResult.hasErrors()) {
            return "profile/password";
        }

        try {
            userService.changePassword(form);
        } catch (ProfileException ex) {
            bindingResult.rejectValue(ex.getField(), "password.invalid", ex.getMessage());
            return "profile/password";
        }

        logout(request, response, authentication);
        return "redirect:/login?passwordChanged";
    }

    private void logout(HttpServletRequest request, HttpServletResponse response,
                        Authentication authentication) {
        // Force a new login after changing credentials.
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        new CookieClearingLogoutHandler("JSESSIONID").logout(request, response, authentication);
    }
}