package sk.ukf.pizzeria.controller;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.CustomerOrderSummaryDto;
import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.service.CustomerOrderService;

import java.util.Set;

@Controller
@RequestMapping("/customer/orders")
public class CustomerOrderController {

    private final CustomerOrderService orderService;

    public CustomerOrderController(CustomerOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public String list(@RequestParam(name = "search", defaultValue = "") String search,
                       @RequestParam(name = "status", required = false) OrderStatus status,
                       @RequestParam(name = "sort", defaultValue = "priority") String sort,
                       @RequestParam(name = "page", defaultValue = "0") int page,
                       @RequestParam(name = "historyPage", defaultValue = "0") int historyPage,
                       @RequestParam(name = "fragment", defaultValue = "false") boolean fragment,
                       Model model, RedirectAttributes redirectAttributes) {
        String term = search.strip();
        if (term.length() > 45) {
            term = term.substring(0, 45);
        }
        String selectedSort = Set.of("priority", "newest", "oldest", "price-asc", "price-desc").contains(sort)
                ? sort : "priority";
        int requestedPage = Math.max(0, Math.min(page, 100000));
        int requestedHistoryPage = Math.max(0, Math.min(historyPage, 100000));
        Page<CustomerOrderSummaryDto> orders = orderService.getOrderSection(term, status, selectedSort, requestedPage, false);
        Page<CustomerOrderSummaryDto> historyOrders = orderService.getOrderSection(term, status, selectedSort, requestedHistoryPage, true);
        int lastPage = Math.max(0, orders.getTotalPages() - 1);
        int lastHistoryPage = Math.max(0, historyOrders.getTotalPages() - 1);
        if (page != requestedPage || requestedPage > lastPage || historyPage != requestedHistoryPage
                || requestedHistoryPage > lastHistoryPage) {
            redirectAttributes.addAttribute("search", term);
            if (status != null) {
                redirectAttributes.addAttribute("status", status.name());
            }
            redirectAttributes.addAttribute("sort", selectedSort);
            redirectAttributes.addAttribute("page", Math.min(requestedPage, lastPage));
            redirectAttributes.addAttribute("historyPage", Math.min(requestedHistoryPage, lastHistoryPage));
            if (fragment) {
                redirectAttributes.addAttribute("fragment", true);
            }
            return "redirect:/customer/orders";
        }
        model.addAttribute("orders", orders);
        model.addAttribute("historyOrders", historyOrders);
        model.addAttribute("showActiveOrders", status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED);
        model.addAttribute("showHistoryOrders", status == null || status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED);
        model.addAttribute("search", term);
        model.addAttribute("selectedStatus", status == null ? "" : status.name());
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("sort", selectedSort);
        return fragment ? "orders/fragments :: results" : "orders/index";
    }

    @GetMapping("/active-summary")
    public String activeSummary(Model model) {
        model.addAttribute("homeActiveOrders", orderService.getHomeActiveOrders());
        return "orders/home-status :: status";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        model.addAttribute("order", orderService.getDetail(id));
        return "orders/detail";
    }

    @PostMapping("/{id}/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markSeen(@PathVariable("id") Long id, @RequestParam("eventId") Long eventId) {
        orderService.markSeen(id, eventId);
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        if (orderService.cancel(id)) {
            redirectAttributes.addFlashAttribute("success", "Objednávka bola zrušená.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Objednávku už nie je možné zrušiť.");
        }
        return "redirect:/customer/orders/" + id;
    }
}