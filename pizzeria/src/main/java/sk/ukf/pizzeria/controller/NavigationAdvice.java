package sk.ukf.pizzeria.controller;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

@ControllerAdvice
public class NavigationAdvice {
    @ModelAttribute("signedIn")
    public boolean signedIn(Principal principal) {
        return principal != null;
    }
}