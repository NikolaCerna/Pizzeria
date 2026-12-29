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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.AddressForm;
import sk.ukf.pizzeria.exception.AddressLookupException;
import sk.ukf.pizzeria.service.AddressService;

@Controller
@RequestMapping("/customer/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @InitBinder("addressForm")
    public void bindAddressForm(WebDataBinder binder) {
        binder.setAllowedFields("street", "houseNumber", "city", "postalCode", "country",
                "apartment", "deliveryNote");
    }

    @GetMapping
    public String list(@RequestParam(name = "checkout", defaultValue = "false") boolean checkout,
                       Model model) {
        model.addAttribute("checkoutContext", checkout);
        model.addAttribute("addresses", addressService.getAddresses());
        return "address/index";
    }

    @GetMapping("/create")
    public String createForm(@RequestParam(name = "checkout", defaultValue = "false") boolean checkout,
                             Model model) {
        AddressForm form = new AddressForm();
        form.setCity("Nitra");
        form.setCountry("Slovensko");
        model.addAttribute("addressForm", form);
        return formView(model, null, checkout);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("addressForm") AddressForm form,
                         BindingResult bindingResult,
                         @RequestParam(name = "checkout", defaultValue = "false") boolean checkout,
                         Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return formView(model, null, checkout);
        }
        Long addressId;

        try {
            addressId = addressService.create(form);

        } catch (AddressLookupException ex) {

            bindingResult.reject(
                    "address.invalid",
                    ex.getMessage()
            );

            return formView(model, null, checkout);
        }
        redirectAttributes.addFlashAttribute("success", "Adresa bola pridaná.");
        if (checkout) {
            redirectAttributes.addFlashAttribute("newCheckoutAddressId", addressId);
            return "redirect:/customer/checkout";
        }
        return "redirect:/customer/addresses";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable("id") Long id,
                           @RequestParam(name = "checkout", defaultValue = "false") boolean checkout,
                           Model model) {
        model.addAttribute("addressForm", addressService.getAddressForm(id));
        return formView(model, id, checkout);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable("id") Long id,
                         @Valid @ModelAttribute("addressForm") AddressForm form,
                         BindingResult bindingResult,
                         @RequestParam(name = "checkout", defaultValue = "false") boolean checkout,
                         Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            // Check ownership even when the submitted fields are invalid.
            addressService.getAddressForm(id);
            return formView(model, id, checkout);
        }
        try {
            addressService.update(id, form);

        } catch (AddressLookupException ex) {

            bindingResult.reject(
                    "address.invalid",
                    ex.getMessage()
            );

            return formView(model, id, checkout);
        }
        redirectAttributes.addFlashAttribute("success", "Adresa bola upravená.");
        return addressList(checkout);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable("id") Long id,
                         @RequestParam(name = "checkout", defaultValue = "false") boolean checkout,
                         RedirectAttributes redirectAttributes) {
        addressService.delete(id);
        redirectAttributes.addFlashAttribute("success", "Adresa bola odstránená.");
        return addressList(checkout);
    }

    @PostMapping("/{id}/default")
    public String setDefault(@PathVariable("id") Long id,
                             @RequestParam(name = "checkout", defaultValue = "false") boolean checkout,
                             RedirectAttributes redirectAttributes) {
        addressService.setDefault(id);
        redirectAttributes.addFlashAttribute("success", "Predvolená adresa bola zmenená.");
        return addressList(checkout);
    }

    private String addressList(boolean checkout) {
        return checkout ? "redirect:/customer/addresses?checkout=true" : "redirect:/customer/addresses";
    }

    private String formView(Model model, Long addressId, boolean checkout) {
        model.addAttribute("checkoutContext", checkout);
        model.addAttribute("editing", addressId != null);
        model.addAttribute("addressId", addressId);
        return "address/form";
    }
}