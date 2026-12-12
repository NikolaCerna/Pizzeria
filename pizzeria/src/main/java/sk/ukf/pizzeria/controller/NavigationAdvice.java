package sk.ukf.pizzeria.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import sk.ukf.pizzeria.dto.CustomerOrderUpdateDto;
import sk.ukf.pizzeria.service.CartService;
import sk.ukf.pizzeria.service.OrderNotificationService;

import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;

@ControllerAdvice
public class NavigationAdvice {
    private final CartService cartService;

    private final OrderNotificationService notifications;

    public NavigationAdvice(CartService cartService, OrderNotificationService notifications) {
        this.cartService = cartService;
        this.notifications = notifications;
    }

    @ModelAttribute("navSection")
    public String navSection(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals("/") || path.equals("/menu") || path.startsWith("/menu/")) return "menu";
        if (path.equals("/login")) return "login";
        if (path.equals("/register")) return "register";
        if (path.equals("/customer/cart") || path.startsWith("/customer/cart/")
                || path.equals("/customer/checkout")) return "cart";
        if (path.equals("/customer/orders") || path.startsWith("/customer/orders/")
                || path.startsWith("/customer/checkout/confirmation/")) return "customer-orders";
        if (path.equals("/courier/orders") || path.startsWith("/courier/orders/")) return "courier-orders";
        if (path.equals("/chef/orders") || path.startsWith("/chef/orders/")) return "chef-orders";
        if (path.equals("/chef/pizzas") || path.startsWith("/chef/pizzas/")) return "chef-pizzas";
        if (path.equals("/chef/ingredients") || path.startsWith("/chef/ingredients/")) return "chef-ingredients";
        if (path.equals("/chef/tags") || path.startsWith("/chef/tags/")) return "chef-tags";
        if (path.equals("/chef/sizes") || path.startsWith("/chef/sizes/")) return "chef-sizes";
        if (path.equals("/profile") || path.startsWith("/profile/")
                || path.equals("/customer/addresses") || path.startsWith("/customer/addresses/")) return "profile";
        return "";
    }

    @ModelAttribute
    public void orderNavigation(HttpServletRequest request, Model model) {
        long count = 0;
        if (request.isUserInRole("CUSTOMER")) {
            List<CustomerOrderUpdateDto> unread = notifications.customerLatestUpdates();
            model.addAttribute("unreadOrderIds", unread.stream()
                    .map(CustomerOrderUpdateDto::orderId).collect(Collectors.toSet()));
            count = unread.size();
        } else if (request.isUserInRole("COURIER")) {
            count = notifications.availableDeliveries();
        } else if (request.isUserInRole("CHEF")) {
            count = notifications.availableKitchenOrders();
        }
        model.addAttribute("orderNavCount", count);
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