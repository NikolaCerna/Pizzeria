package sk.ukf.pizzeria.controller;

import org.springframework.stereotype.Controller;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import sk.ukf.pizzeria.dto.PizzaDto;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sk.ukf.pizzeria.service.PizzaService;
import sk.ukf.pizzeria.service.CustomerOrderService;

@Controller
public class HomeController {

    private final PizzaService pizzaService;

    private final CustomerOrderService customerOrders;

    public HomeController(PizzaService pizzaService, CustomerOrderService customerOrders) {
        this.pizzaService = pizzaService;
        this.customerOrders = customerOrders;
    }

    @GetMapping({"/", "/menu"})
    public String home(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "tagId", required = false) Long tagId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "sort", defaultValue = "name-asc") String sort,
            Model model, HttpServletRequest request
    ) {
        if (request.isUserInRole("COURIER")) {
            return "redirect:/courier/orders";
        }
        if (request.isUserInRole("CHEF") && !"/menu".equals(request.getServletPath())) {
            return "redirect:/chef/orders";
        }
        if (request.isUserInRole("CUSTOMER")) {
            model.addAttribute("homeActiveOrders", customerOrders.getHomeActiveOrders());
        }
        Page<PizzaDto> pizzas = pizzaService.getMenu(search, tagId, page, sort);
        model.addAttribute("pizzas", pizzas);
        if (pizzas.isEmpty() && pizzas.getNumber() == 0) {
            model.addAttribute("suggestions", pizzaService.getSearchSuggestions(search, tagId));
        }

        model.addAttribute("tags",
                pizzaService.getAvailableTags());

        model.addAttribute("search", search);
        model.addAttribute("tagId", tagId);
        model.addAttribute("sort", sort);

        return "home";
    }
}