package sk.ukf.pizzeria.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import sk.ukf.pizzeria.service.CartService;
import sk.ukf.pizzeria.service.OrderNotificationService;
import jakarta.servlet.http.HttpSession;

import java.security.Principal;

@ControllerAdvice
public class NavigationAdvice {
    private final CartService cartService;

    public static final String SEEN_ORDER_UPDATE = "customerSeenOrderUpdate";
    private final OrderNotificationService notifications;

    public NavigationAdvice(CartService cartService, OrderNotificationService notifications) {
        this.cartService = cartService;
        this.notifications = notifications;
    }

    @ModelAttribute("orderNavCount")
    public long orderNavCount(HttpServletRequest request) {

        if (request.isUserInRole("CUSTOMER")) {

            HttpSession session = request.getSession(false);

            Object seen = session == null
                    ? null
                    : session.getAttribute(SEEN_ORDER_UPDATE);

            return notifications.customerUpdates(
                    seen instanceof Long id ? id : 0L
            );
        }

        if (request.isUserInRole("COURIER")) {
            return notifications.availableDeliveries();
        }

        if (request.isUserInRole("CHEF")) {
            return notifications.availableKitchenOrders();
        }

        return 0L;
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

    @ModelAttribute("courierSignedIn")
    public boolean courierSignedIn(HttpServletRequest request) {
        return request.isUserInRole("COURIER");
    }

    @ModelAttribute("chefSignedIn")
    public boolean chefSignedIn(HttpServletRequest request) {
        return request.isUserInRole("CHEF");
    }
}