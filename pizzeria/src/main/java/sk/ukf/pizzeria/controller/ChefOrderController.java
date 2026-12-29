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
            @RequestParam(name = "tab", defaultValue = "new") String tab,
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "fragment", defaultValue = "false") boolean fragment,
            Model model,
            RedirectAttributes redirect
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

        String term = search.trim();

        if (term.length() > 45) {
            term = term.substring(0, 45);
        }

        int requestedPage = Math.max(0, Math.min(page, 100000));

        var orders = chefOrderService.getOrders(
                selectedTab,
                term,
                selectedSort,
                requestedPage
        );

        int lastPage = Math.max(0, orders.getTotalPages() - 1);

        if (page != requestedPage || requestedPage > lastPage) {

            redirect.addAttribute("tab", selectedTab);
            redirect.addAttribute("search", term);
            redirect.addAttribute("sort", selectedSort);
            redirect.addAttribute(
                    "page",
                    Math.min(requestedPage, lastPage)
            );

            if (fragment) {
                redirect.addAttribute("fragment", true);
            }

            return "redirect:/chef/orders";
        }

        model.addAttribute("orders", orders);
        model.addAttribute("tab", selectedTab);
        model.addAttribute("search", term);
        model.addAttribute("sort", selectedSort);

        if (selectedTab.equals("new")) {
            model.addAttribute("activeOrders", chefOrderService.getOrders(
                    "preparation", "", "oldest", 0));
        }

        return fragment
                ? "chef/orders/fragments :: refresh"
                : "chef/orders/index";
    }

    @GetMapping("/{id}")
    public String detail(
            @PathVariable("id") Long id,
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
            @PathVariable("id") Long id,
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
            @PathVariable("id") Long id,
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