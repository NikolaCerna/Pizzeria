package sk.ukf.pizzeria.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import sk.ukf.pizzeria.service.CartService;

import java.security.Principal;

@ControllerAdvice
public class NavigationAdvice {
    private final CartService cartService;

    public NavigationAdvice(CartService cartService) {
        this.cartService = cartService;
    }

    @ModelAttribute("cartQuantity")
    public long cartQuantity(HttpServletRequest request) {
        return request.isUserInRole("CUSTOMER") ? cartService.getCartQuantity() : 0L;
    }

    @ModelAttribute("signedIn")
    public boolean signedIn(Principal principal) {
        return principal != null;
    }

    @ModelAttribute("customerSignedIn")
    public boolean customerSignedIn(HttpServletRequest request) {
        return request.isUserInRole("CUSTOMER");
    }

    @ModelAttribute("chefSignedIn")
    public boolean chefSignedIn(HttpServletRequest request) {
        return request.isUserInRole("CHEF");
    }
}