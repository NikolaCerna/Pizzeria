package sk.ukf.pizzeria.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.CartItemForm;
import sk.ukf.pizzeria.dto.CartQuantityForm;
import sk.ukf.pizzeria.exception.CartException;
import sk.ukf.pizzeria.service.CartService;
import sk.ukf.pizzeria.service.PizzaService;

@Controller
@RequestMapping("/customer/cart")
public class CartController {

    private final CartService cartService;
    private final PizzaService pizzaService;

    public CartController(CartService cartService, PizzaService pizzaService) {
        this.cartService = cartService;
        this.pizzaService = pizzaService;
    }

    @InitBinder("cartForm")
    public void bindCartForm(WebDataBinder binder) {
        binder.setAllowedFields("variantId", "quantity");
    }

    @InitBinder("quantityForm")
    public void bindQuantityForm(WebDataBinder binder) {
        binder.setAllowedFields("quantity");
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("quantityForm", new CartQuantityForm());
        return cartView(model);
    }

    @PostMapping("/add/{slug}")
    public String add(@PathVariable("slug") String slug,
                      @Valid @ModelAttribute("cartForm") CartItemForm form,
                      BindingResult bindingResult, Model model,
                      RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                cartService.add(slug, form);
            } catch (CartException exception) {
                bindingResult.rejectValue(exception.getField(), "cart.invalid", exception.getMessage());
            }
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("pizza", pizzaService.getPizzaDetail(slug));
            return "menu/detail";
        }
        redirectAttributes.addFlashAttribute("success", "Pizza bola pridaná do košíka.");
        redirectAttributes.addAttribute("slug", slug);
        return "redirect:/menu/{slug}";
    }

    @PostMapping("/{id}/quantity")
    public String update(@PathVariable("id") Long id,
                         @Valid @ModelAttribute("quantityForm") CartQuantityForm form,
                         BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            cartService.checkOwnership(id);
        } else {
            try {
                cartService.updateQuantity(id, form.getQuantity());
            } catch (CartException exception) {
                bindingResult.rejectValue(exception.getField(), "cart.invalid", exception.getMessage());
            }
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("editingItemId", id);
            return cartView(model);
        }
        return "redirect:/customer/cart";
    }

    @PostMapping("/{id}/delete")
    public String remove(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        cartService.remove(id);
        redirectAttributes.addFlashAttribute("success", "Položka bola odstránená z košíka.");
        return "redirect:/customer/cart";
    }

    @PostMapping("/clear")
    public String clear(RedirectAttributes redirectAttributes) {
        cartService.clear();
        redirectAttributes.addFlashAttribute("success", "Košík bol vyprázdnený.");
        return "redirect:/customer/cart";
    }

    private String cartView(Model model) {
        model.addAttribute("cart", cartService.getCart());
        return "cart/index";
    }
}