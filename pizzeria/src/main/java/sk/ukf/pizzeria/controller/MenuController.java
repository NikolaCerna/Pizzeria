package sk.ukf.pizzeria.controller;

import org.springframework.stereotype.Controller;
import org.springframework.data.domain.Page;
import sk.ukf.pizzeria.dto.PizzaDto;
import sk.ukf.pizzeria.dto.CartItemForm;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.service.PizzaService;

@Controller
@RequestMapping("/menu")
public class MenuController {

    private final PizzaService pizzaService;

    public MenuController(PizzaService pizzaService) {
        this.pizzaService = pizzaService;
    }

    @GetMapping
    public String redirectMenu(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long tagId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "name-asc") String sort,
            RedirectAttributes redirect
    ) {
        redirect.addAttribute("search", search);

        if (tagId != null) {
            redirect.addAttribute("tagId", tagId);
        }

        redirect.addAttribute("page", page);
        redirect.addAttribute("sort", sort);

        return "redirect:/#menu";
    }

    @GetMapping("/fragment")
    public String menuFragment(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long tagId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "name-asc") String sort,
            Model model
    ) {
        Page<PizzaDto> pizzas = pizzaService.getMenu(search, tagId, page, sort);
        model.addAttribute("pizzas", pizzas);
        if (pizzas.isEmpty() && pizzas.getNumber() == 0) {
            model.addAttribute("suggestions", pizzaService.getSearchSuggestions(search, tagId));
        }

        model.addAttribute("search", search);
        model.addAttribute("tagId", tagId);
        model.addAttribute("sort", sort);

        return "menu/fragments :: batch";
    }

    @GetMapping("/{slug}")
    public String detail(
            @PathVariable String slug,
            Model model
    ) {
        PizzaDto pizza = pizzaService.getPizzaDetail(slug);
        model.addAttribute("pizza", pizza);
        model.addAttribute("loginPizzaSlug", pizza.slug());
        CartItemForm form = new CartItemForm();
        form.setQuantity(1);
        if (!pizza.variants().isEmpty()) {
            form.setVariantId(pizza.variants().get(0).id());
        }
        model.addAttribute("cartForm", form);

        return "menu/detail";
    }
}