package sk.ukf.pizzeria.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.PizzaFormDto;
import sk.ukf.pizzeria.service.PizzaManagementService;

import java.util.stream.Collectors;

@Controller
@RequestMapping("/chef/pizzas")
public class PizzaManagementController {

    private final PizzaManagementService pizzaManagementService;

    public PizzaManagementController(
            PizzaManagementService pizzaManagementService
    ) {
        this.pizzaManagementService = pizzaManagementService;
    }

    @GetMapping
    public String index(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "name-asc") String sort,
            Model model
    ) {

        model.addAttribute(
                "pizzas",
                pizzaManagementService.findAll(
                        search, status, page, sort
                )
        );

        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);

        return "chef/pizzas/index";
    }

    @GetMapping("/new")
    public String createForm(Model model) {

        model.addAttribute(
                "pizzaForm",
                pizzaManagementService.getNewForm()
        );

        loadFormOptions(model);

        return "chef/pizzas/form";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("pizzaForm")
            PizzaFormDto dto,
            BindingResult result,
            @RequestParam(name = "image", required = false)
            MultipartFile image,
            Model model,
            RedirectAttributes redirect
    ) {

        if (result.hasErrors()) {

            loadFormOptions(model);

            return "chef/pizzas/form";
        }

        try {

            pizzaManagementService.create(dto, image);

        } catch (IllegalArgumentException ex) {

            result.reject(
                    "pizza.invalid", ex.getMessage()
            );

            loadFormOptions(model);

            return "chef/pizzas/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "pizza.conflict",
                    "Pizzu sa nepodarilo uložiť."
            );

            loadFormOptions(model);

            return "chef/pizzas/form";
        }

        redirect.addFlashAttribute(
                "success", "Pizza bola pridaná."
        );

        return "redirect:/chef/pizzas";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirect
    ) {

        try {

            model.addAttribute(
                    "pizzaForm",
                    pizzaManagementService.getEditForm(id)
            );

        } catch (IllegalArgumentException ex) {

            redirect.addFlashAttribute(
                    "errorMessage", ex.getMessage()
            );

            return "redirect:/chef/pizzas";
        }

        model.addAttribute("pizzaId", id);

        loadFormOptions(model);

        return "chef/pizzas/form";
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable Long id,
            @Valid @ModelAttribute("pizzaForm")
            PizzaFormDto dto,
            BindingResult result,
            @RequestParam(name = "image", required = false)
            MultipartFile image,
            Model model,
            RedirectAttributes redirect
    ) {

        model.addAttribute("pizzaId", id);

        if (result.hasErrors()) {

            loadFormOptions(model);

            return "chef/pizzas/form";
        }

        try {

            pizzaManagementService.update(id, dto, image);

        } catch (IllegalArgumentException ex) {

            result.reject(
                    "pizza.invalid", ex.getMessage()
            );

            loadFormOptions(model);

            return "chef/pizzas/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "pizza.conflict",
                    "Pizzu sa nepodarilo uložiť."
            );

            loadFormOptions(model);

            return "chef/pizzas/form";
        }

        redirect.addFlashAttribute(
                "success", "Pizza bola upravená."
        );

        return "redirect:/chef/pizzas";
    }

    private void loadFormOptions(Model model) {

        Object pizzaId = model.asMap().get("pizzaId");

        model.addAttribute(
                "pizzaImagePath",
                pizzaId instanceof Long id
                        ? pizzaManagementService.getImagePath(id)
                        : "/images/pizza-placeholder.svg"
        );

        model.addAttribute(
                "baseIngredients",
                pizzaManagementService.getBaseIngredients()
        );

        model.addAttribute(
                "regularIngredients",
                pizzaManagementService.getRegularIngredients()
        );

        model.addAttribute(
                "availableTags",
                pizzaManagementService.getTags()
        );

        model.addAttribute(
                "sizeOptions",
                pizzaManagementService.getSizes()
                        .stream()
                        .collect(Collectors.toMap(
                                size -> size.getId(),
                                size -> size
                        ))
        );
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(
            @PathVariable Long id,
            RedirectAttributes redirect
    ) {

        try {

            pizzaManagementService.deactivate(id);

            redirect.addFlashAttribute(
                    "success",
                    "Pizza bola vyradená z ponuky."
            );

        } catch (IllegalArgumentException ex) {

            redirect.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/chef/pizzas";
    }

    @PostMapping("/{id}/restore")
    public String restore(
            @PathVariable Long id,
            RedirectAttributes redirect
    ) {

        try {

            pizzaManagementService.restore(id);

            redirect.addFlashAttribute(
                    "success",
                    "Pizza bola opäť zaradená do ponuky."
            );

        } catch (IllegalArgumentException ex) {

            redirect.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/chef/pizzas";
    }
}