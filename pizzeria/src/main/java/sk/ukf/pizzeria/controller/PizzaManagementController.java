package sk.ukf.pizzeria.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sk.ukf.pizzeria.service.PizzaManagementService;

@Controller
@RequestMapping("/chef/pizzas")
public class PizzaManagementController {

    private final PizzaManagementService pizzaManagementService;

    public PizzaManagementController(
            PizzaManagementService pizzaManagementService
    ) {
        this.pizzaManagementService = pizzaManagementService;
    }

    @GetMapping
    public String index(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "name-asc") String sort,
            Model model
    ) {

        model.addAttribute(
                "pizzas",
                pizzaManagementService.findAll(
                        search, status, page, sort
                )
        );

        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);

        return "chef/pizzas/index";
    }
}