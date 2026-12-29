package sk.ukf.pizzeria.controller;

import jakarta.servlet.http.HttpSession;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.AddressView;
import sk.ukf.pizzeria.dto.CartDto;
import sk.ukf.pizzeria.dto.CheckoutForm;
import sk.ukf.pizzeria.exception.CheckoutException;
import sk.ukf.pizzeria.service.AddressService;
import sk.ukf.pizzeria.service.CartService;
import sk.ukf.pizzeria.service.CheckoutService;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Controller
@RequestMapping("/customer/checkout")
public class CheckoutController {

    private static final String ADDRESS_KEY = "checkoutAddressDraftKey";
    private static final String FORM_DRAFT = "checkoutFormDraft";

    private final CheckoutService checkoutService;
    private final CartService cartService;
    private final AddressService addressService;

    public CheckoutController(CheckoutService checkoutService, CartService cartService,
                              AddressService addressService) {
        this.checkoutService = checkoutService;
        this.cartService = cartService;
        this.addressService = addressService;
    }

    @InitBinder("checkoutForm")
    public void bindCheckoutForm(WebDataBinder binder) {
        binder.setAllowedFields("addressId", "recipientName", "phone", "paymentMethod", "quotedTotal");
    }

    @GetMapping
    public String form(Model model, HttpSession session) {
        // A temporary draft is only used when returning from address management.
        CheckoutForm form = (CheckoutForm) session.getAttribute(FORM_DRAFT);
        session.removeAttribute(FORM_DRAFT);
        if (form == null) {
            form = checkoutService.newForm();
        }

        List<AddressView> addresses = addressService.getDeliveryAddresses();
        Object createdAddress = model.asMap().get("newCheckoutAddressId");
        boolean selectNewAddress = createdAddress instanceof Long id && containsAddress(addresses, id);
        if (selectNewAddress) {
            form.setAddressId((Long) createdAddress);
        } else if (!containsAddress(addresses, form.getAddressId())) {
            form.setAddressId(null);
        }

        model.addAttribute("checkoutForm", form);
        return checkoutView(model, session, addresses, selectNewAddress);
    }

    @PostMapping("/addresses")
    public String manageAddresses(@ModelAttribute("checkoutForm") CheckoutForm form,
                                  BindingResult bindingResult,
                                  @RequestParam(name = "create", defaultValue = "false") boolean create,
                                  HttpSession session) {
        // No order is placed here. Keep the form while the customer manages their addresses.
        // Limit the retained text even though the final order is validated separately.
        if (form.getRecipientName() != null && form.getRecipientName().length() > 150) {
            form.setRecipientName(form.getRecipientName().substring(0, 150));
        }
        if (form.getPhone() != null && form.getPhone().length() > 16) {
            form.setPhone(form.getPhone().substring(0, 16));
        }
        form.setQuotedTotal(null);
        session.setAttribute(FORM_DRAFT, form);
        return create ? "redirect:/customer/addresses/create?checkout=true"
                : "redirect:/customer/addresses?checkout=true";
    }

    @PostMapping
    public String place(@Valid @ModelAttribute("checkoutForm") CheckoutForm form,
                        BindingResult bindingResult, Model model, HttpSession session,
                        RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                Long orderId = checkoutService.placeOrder(form);
                Object key = session.getAttribute(ADDRESS_KEY);
                session.removeAttribute(ADDRESS_KEY);
                session.removeAttribute(FORM_DRAFT);
                if (key != null) {
                    redirectAttributes.addFlashAttribute("completedCheckoutDraftKey", key);
                }
                return "redirect:/customer/checkout/confirmation/" + orderId;
            } catch (CheckoutException exception) {
                if (exception.getField() == null) {
                    bindingResult.reject("checkout.invalid", exception.getMessage());
                } else {
                    bindingResult.rejectValue(exception.getField(), "checkout.invalid", exception.getMessage());
                }
            }
        }
        return checkoutView(model, session, addressService.getDeliveryAddresses(), true);
    }

    @GetMapping("/confirmation/{id}")
    public String confirmation(@PathVariable("id") Long id, Model model) {
        model.addAttribute("order", checkoutService.getConfirmation(id));
        model.addAttribute("orderId", id);
        return "checkout/confirmation";
    }

    private String checkoutView(Model model, HttpSession session, List<AddressView> addresses,
                                boolean preferServerSelection) {
        CartDto cart = cartService.getCart();
        String key = (String) session.getAttribute(ADDRESS_KEY);
        if (key == null) {
            key = UUID.randomUUID().toString();
            session.setAttribute(ADDRESS_KEY, key);
        }
        model.addAttribute("cart", cart);
        model.addAttribute("addresses", addresses);
        model.addAttribute("checkoutDraftKey", key);
        model.addAttribute("preferServerSelection", preferServerSelection);
        return "checkout/index";
    }

    private boolean containsAddress(List<AddressView> addresses, Long id) {
        return id != null && addresses.stream().anyMatch(address -> Objects.equals(address.id(), id));
    }
}