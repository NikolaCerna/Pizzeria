package sk.ukf.pizzeria.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sk.ukf.pizzeria.service.PizzaService;

@Controller
@RequestMapping("/menu")
public class MenuController {

    private final PizzaService pizzaService;

    public MenuController(PizzaService pizzaService) {
        this.pizzaService = pizzaService;
    }

    @GetMapping
    public String menu(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long tagId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "name-asc") String sort,
            Model model
    ) {
        model.addAttribute(
                "pizzas",
                pizzaService.getMenu(search, tagId, page, sort)
        );

        model.addAttribute(
                "tags",
                pizzaService.getAvailableTags()
        );

        model.addAttribute("search", search);
        model.addAttribute("tagId", tagId);
        model.addAttribute("sort", sort);

        return "menu/index";
    }

    @GetMapping("/{slug}")
    public String detail(
            @PathVariable String slug,
            Model model
    ) {
        model.addAttribute(
                "pizza",
                pizzaService.getPizzaDetail(slug)
        );

        return "menu/detail";
    }
}