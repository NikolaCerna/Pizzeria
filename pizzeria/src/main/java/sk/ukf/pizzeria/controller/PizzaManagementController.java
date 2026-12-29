package sk.ukf.pizzeria.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.PizzaFormDto;
import sk.ukf.pizzeria.dto.ManagedPizzaDto;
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

    public record PizzaListState(String search, String status, int page, String sort) {
    }

    @ModelAttribute("listState")
    public PizzaListState listState(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "status", defaultValue = "all") String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "sort", defaultValue = "name-asc") String sort
    ) {
        return new PizzaListState(search, status, Math.max(0, page), sort);
    }

    @GetMapping
    public String index(@ModelAttribute(value = "listState", binding = false) PizzaListState state,
                        Model model, RedirectAttributes redirect) {
        Page<ManagedPizzaDto> pizzas = pizzaManagementService.findAll(
                state.search(), state.status(), state.page(), state.sort());
        int lastPage = Math.max(0, pizzas.getTotalPages() - 1);
        if (state.page() > lastPage) {
            return redirectToList(new PizzaListState(state.search(), state.status(), lastPage, state.sort()), redirect);
        }
        model.addAttribute("pizzas", pizzas);
        model.addAttribute("search", state.search());
        model.addAttribute("status", state.status());
        model.addAttribute("sort", state.sort());
        return "chef/pizzas/index";
    }

    private String redirectToList(PizzaListState state, RedirectAttributes redirect) {
        redirect.addAttribute("page", state.page());
        redirect.addAttribute("status", state.status());
        redirect.addAttribute("sort", state.sort());
        if (!state.search().isBlank()) {
            redirect.addAttribute("search", state.search());
        }
        return "redirect:/chef/pizzas";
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
            @ModelAttribute(value = "listState", binding = false) PizzaListState state,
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

        return redirectToList(state, redirect);
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable("id") Long id,
            Model model,
            @ModelAttribute(value = "listState", binding = false) PizzaListState state,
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

            return redirectToList(state, redirect);
        }

        model.addAttribute("pizzaId", id);

        loadFormOptions(model);

        return "chef/pizzas/form";
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("pizzaForm")
            PizzaFormDto dto,
            BindingResult result,
            @RequestParam(name = "image", required = false)
            MultipartFile image,
            Model model,
            @ModelAttribute(value = "listState", binding = false) PizzaListState state,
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

        return redirectToList(state, redirect);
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
            @PathVariable("id") Long id,
            @ModelAttribute(value = "listState", binding = false) PizzaListState state,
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

        return redirectToList(state, redirect);
    }

    @PostMapping("/{id}/restore")
    public String restore(
            @PathVariable("id") Long id,
            @ModelAttribute(value = "listState", binding = false) PizzaListState state,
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

        return redirectToList(state, redirect);
    }
}