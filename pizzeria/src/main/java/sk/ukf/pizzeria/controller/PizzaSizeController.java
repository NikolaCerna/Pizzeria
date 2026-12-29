package sk.ukf.pizzeria.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.PizzaSizeFormDto;
import sk.ukf.pizzeria.service.PizzaSizeService;

@Controller
@RequestMapping("/chef/sizes")
public class PizzaSizeController {

    private final PizzaSizeService pizzaSizeService;

    public PizzaSizeController(PizzaSizeService pizzaSizeService) {
        this.pizzaSizeService = pizzaSizeService;
    }

    @GetMapping
    public String index(Model model) {

        model.addAttribute("sizes", pizzaSizeService.findAll());

        return "chef/sizes/index";
    }

    @GetMapping("/new")
    public String createForm(Model model) {

        model.addAttribute("sizeForm", new PizzaSizeFormDto());

        return "chef/sizes/form";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("sizeForm") PizzaSizeFormDto dto,
            BindingResult result,
            RedirectAttributes redirect
    ) {

        if (result.hasErrors()) {
            return "chef/sizes/form";
        }

        try {

            pizzaSizeService.create(dto);

        } catch (IllegalArgumentException ex) {

            result.reject("size.invalid", ex.getMessage());

            return "chef/sizes/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "size.conflict",
                    "Veľkosť sa nepodarilo uložiť."
            );

            return "chef/sizes/form";
        }

        redirect.addFlashAttribute(
                "success", "Veľkosť bola pridaná."
        );

        return "redirect:/chef/sizes";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable("id") Long id,
            Model model
    ) {

        model.addAttribute("sizeId", id);
        model.addAttribute("sizeForm", pizzaSizeService.getForm(id));

        return "chef/sizes/form";
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("sizeForm") PizzaSizeFormDto dto,
            BindingResult result,
            Model model,
            RedirectAttributes redirect
    ) {

        model.addAttribute("sizeId", id);

        if (result.hasErrors()) {
            return "chef/sizes/form";
        }

        try {

            pizzaSizeService.update(id, dto);

        } catch (IllegalArgumentException ex) {

            result.reject("size.invalid", ex.getMessage());

            return "chef/sizes/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "size.conflict",
                    "Veľkosť sa nepodarilo uložiť."
            );

            return "chef/sizes/form";
        }

        redirect.addFlashAttribute(
                "success", "Veľkosť bola upravená."
        );

        return "redirect:/chef/sizes";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(
            @PathVariable("id") Long id,
            RedirectAttributes redirect
    ) {

        pizzaSizeService.deactivate(id);

        redirect.addFlashAttribute(
                "success", "Veľkosť bola vyradená."
        );

        return "redirect:/chef/sizes";
    }

    @PostMapping("/{id}/restore")
    public String restore(
            @PathVariable("id") Long id,
            RedirectAttributes redirect
    ) {

        pizzaSizeService.restore(id);

        redirect.addFlashAttribute(
                "success", "Veľkosť bola opäť aktivovaná."
        );

        return "redirect:/chef/sizes";
    }
}