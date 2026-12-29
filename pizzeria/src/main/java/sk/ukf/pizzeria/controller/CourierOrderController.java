package sk.ukf.pizzeria.controller;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.CourierOrderSummaryDto;
import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.service.CourierOrderService;

import java.util.Set;

@Controller
@RequestMapping("/courier/orders")
public class CourierOrderController {
    private final CourierOrderService orderService;

    public CourierOrderController(CourierOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public String list(@RequestParam(name = "status", defaultValue = "READY") OrderStatus status,
                       @RequestParam(name = "search", defaultValue = "") String search,
                       @RequestParam(name = "sort", defaultValue = "priority") String sort,
                       @RequestParam(name = "page", defaultValue = "0") int page,
                       @RequestParam(name = "fragment", defaultValue = "false") boolean fragment,
                       Model model, RedirectAttributes redirectAttributes) {
        OrderStatus selected = Set.of(OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED).contains(status) ? status : OrderStatus.READY;
        String term = search.strip();
        if (term.length() > 45) {
            term = term.substring(0, 45);
        }
        String selectedSort = Set.of("priority", "oldest", "newest").contains(sort) ? sort : "priority";
        int requestedPage = Math.max(0, Math.min(page, 100000));
        Page<CourierOrderSummaryDto> orders = orderService.getOrders(selected, term, selectedSort, requestedPage);
        int lastPage = Math.max(0, orders.getTotalPages() - 1);
        if (page != requestedPage || requestedPage > lastPage) {
            redirectAttributes.addAttribute("status", selected.name());
            redirectAttributes.addAttribute("search", term);
            redirectAttributes.addAttribute("sort", selectedSort);
            redirectAttributes.addAttribute("page", Math.min(requestedPage, lastPage));
            if (fragment) {
                redirectAttributes.addAttribute("fragment", true);
            }
            return "redirect:/courier/orders";
        }
        model.addAttribute("orders", orders);
        model.addAttribute("selectedStatus", selected.name());
        model.addAttribute("search", term);
        model.addAttribute("sort", selectedSort);
        if (selected == OrderStatus.READY) {
            model.addAttribute("activeOrders", orderService.getOrders(
                    OrderStatus.OUT_FOR_DELIVERY, "", "oldest", 0));
        }
        return fragment ? "courier/fragments :: refresh" : "courier/index";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        model.addAttribute("delivery", orderService.getDetail(id));
        return "courier/detail";
    }

    @PostMapping("/{id}/claim")
    public String claim(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        if (orderService.claim(id)) {
            redirectAttributes.addFlashAttribute("success", "Objednávku ste prevzali na rozvoz.");
            return "redirect:/courier/orders/" + id;
        }
        redirectAttributes.addFlashAttribute("errorMessage", "Objednávka nie je dostupná na prevzatie. Obnovte prehľad a skontrolujte jej stav, adresu a úhradu.");
        return "redirect:/courier/orders";
    }

    @PostMapping("/{id}/deliver")
    public String deliver(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        if (orderService.deliver(id)) {
            redirectAttributes.addFlashAttribute("success", "Objednávka bola doručená.");
            return "redirect:/courier/orders";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Objednávku nie je možné označiť za doručenú. Skontrolujte jej stav a úhradu.");
        }
        return "redirect:/courier/orders/" + id;
    }
}