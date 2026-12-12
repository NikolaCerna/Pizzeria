package sk.ukf.pizzeria.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.service.ChefOrderService;

@Controller
@RequestMapping("/chef/orders")
public class ChefOrderController {

    private final ChefOrderService chefOrderService;

    public ChefOrderController(
            ChefOrderService chefOrderService
    ) {
        this.chefOrderService = chefOrderService;
    }

    @GetMapping
    public String index(
            @RequestParam(defaultValue = "new") String tab,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {

        String selectedTab = switch (tab) {
            case "preparation" -> "preparation";
            case "history" -> "history";
            default -> "new";
        };

        String selectedSort = switch (sort == null ? "" : sort) {
            case "oldest" -> "oldest";
            case "newest" -> "newest";
            case "price-asc" -> "price-asc";
            case "price-desc" -> "price-desc";
            default -> selectedTab.equals("history")
                    ? "newest" : "oldest";
        };

        model.addAttribute(
                "orders",
                chefOrderService.getOrders(
                        selectedTab,
                        search,
                        selectedSort,
                        page
                )
        );

        model.addAttribute("tab", selectedTab);
        model.addAttribute("search", search);
        model.addAttribute("sort", selectedSort);

        return "chef/orders/index";
    }

    @GetMapping("/{id}")
    public String detail(
            @PathVariable Long id,
            Model model
    ) {

        model.addAttribute(
                "order",
                chefOrderService.getDetail(id)
        );

        return "chef/orders/detail";
    }

    @PostMapping("/{id}/accept")
    public String accept(
            @PathVariable Long id,
            RedirectAttributes redirect
    ) {

        try {

            chefOrderService.accept(id);

        } catch (IllegalArgumentException ex) {

            redirect.addFlashAttribute(
                    "errorMessage", ex.getMessage()
            );

            return "redirect:/chef/orders?tab=new";
        }

        redirect.addFlashAttribute(
                "success",
                "Objednávku ste úspešne prevzali."
        );

        return "redirect:/chef/orders/" + id;
    }

    @PostMapping("/{id}/finish")
    public String finish(
            @PathVariable Long id,
            RedirectAttributes redirect
    ) {

        try {

            chefOrderService.finish(id);

        } catch (IllegalArgumentException ex) {

            redirect.addFlashAttribute(
                    "errorMessage", ex.getMessage()
            );

            return "redirect:/chef/orders?tab=preparation";
        }

        redirect.addFlashAttribute(
                "success",
                "Objednávka je pripravená na rozvoz."
        );

        return "redirect:/chef/orders?tab=preparation";
    }
}