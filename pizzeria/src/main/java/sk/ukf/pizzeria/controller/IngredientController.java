package sk.ukf.pizzeria.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.IngredientFormDto;
import sk.ukf.pizzeria.service.IngredientService;

@Controller
@RequestMapping("/chef/ingredients")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(
            IngredientService ingredientService
    ) {
        this.ingredientService = ingredientService;
    }

    @GetMapping
    public String index(Model model) {

        model.addAttribute(
                "ingredients",
                ingredientService.findAll()
        );

        return "chef/ingredients/index";
    }

    @GetMapping("/new")
    public String createForm(Model model) {

        model.addAttribute(
                "ingredientForm",
                new IngredientFormDto()
        );

        return "chef/ingredients/form";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("ingredientForm")
            IngredientFormDto dto,
            BindingResult result,
            RedirectAttributes redirect
    ) {

        if (result.hasErrors()) {
            return "chef/ingredients/form";
        }

        try {
            ingredientService.create(dto);

        } catch (IllegalArgumentException ex) {

            result.rejectValue(
                    "name",
                    "ingredient.invalid",
                    ex.getMessage()
            );

            return "chef/ingredients/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "ingredient.conflict",
                    "Ingredienciu sa nepodarilo uložiť."
            );

            return "chef/ingredients/form";
        }

        redirect.addFlashAttribute(
                "success",
                "Ingrediencia bola pridaná."
        );

        return "redirect:/chef/ingredients";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable Long id,
            Model model
    ) {

        model.addAttribute("ingredientId", id);
        model.addAttribute(
                "ingredientForm",
                ingredientService.getForm(id)
        );

        return "chef/ingredients/form";
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable Long id,
            @Valid @ModelAttribute("ingredientForm")
            IngredientFormDto dto,
            BindingResult result,
            Model model,
            RedirectAttributes redirect
    ) {

        model.addAttribute("ingredientId", id);

        if (result.hasErrors()) {
            return "chef/ingredients/form";
        }

        try {
            ingredientService.update(id, dto);

        } catch (IllegalArgumentException ex) {

            result.rejectValue(
                    "name",
                    "ingredient.invalid",
                    ex.getMessage()
            );

            return "chef/ingredients/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "ingredient.conflict",
                    "Ingredienciu sa nepodarilo uložiť."
            );

            return "chef/ingredients/form";
        }

        redirect.addFlashAttribute(
                "success",
                "Ingrediencia bola upravená."
        );

        return "redirect:/chef/ingredients";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(
            @PathVariable Long id,
            RedirectAttributes redirect
    ) {

        try {
            ingredientService.deactivate(id);

            redirect.addFlashAttribute(
                    "success",
                    "Ingrediencia bola vyradená."
            );

        } catch (IllegalArgumentException ex) {

            redirect.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/chef/ingredients";
    }

    @PostMapping("/{id}/restore")
    public String restore(
            @PathVariable Long id,
            RedirectAttributes redirect
    ) {

        ingredientService.restore(id);

        redirect.addFlashAttribute(
                "success",
                "Ingrediencia bola opäť aktivovaná."
        );

        return "redirect:/chef/ingredients";
    }
}