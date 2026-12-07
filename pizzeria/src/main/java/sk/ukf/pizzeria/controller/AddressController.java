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
import sk.ukf.pizzeria.dto.AddressForm;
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
    public String list(Model model) {
        model.addAttribute("addresses", addressService.getAddresses());
        return "address/index";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        AddressForm form = new AddressForm();
        form.setCountry("Slovensko");
        model.addAttribute("addressForm", form);
        return formView(model, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("addressForm") AddressForm form,
                         BindingResult bindingResult, Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return formView(model, null);
        }
        addressService.create(form);
        redirectAttributes.addFlashAttribute("success", "Adresa bola pridaná.");
        return "redirect:/customer/addresses";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("addressForm", addressService.getAddressForm(id));
        return formView(model, id);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("addressForm") AddressForm form,
                         BindingResult bindingResult, Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            // Check ownership even when the submitted fields are invalid.
            addressService.getAddressForm(id);
            return formView(model, id);
        }
        addressService.update(id, form);
        redirectAttributes.addFlashAttribute("success", "Adresa bola upravená.");
        return "redirect:/customer/addresses";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        addressService.delete(id);
        redirectAttributes.addFlashAttribute("success", "Adresa bola odstránená.");
        return "redirect:/customer/addresses";
    }

    @PostMapping("/{id}/default")
    public String setDefault(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        addressService.setDefault(id);
        redirectAttributes.addFlashAttribute("success", "Predvolená adresa bola zmenená.");
        return "redirect:/customer/addresses";
    }

    private String formView(Model model, Long addressId) {
        model.addAttribute("editing", addressId != null);
        model.addAttribute("addressId", addressId);
        return "address/form";
    }
}