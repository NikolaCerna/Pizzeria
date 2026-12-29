package sk.ukf.pizzeria.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.ukf.pizzeria.dto.TagFormDto;
import sk.ukf.pizzeria.service.TagService;

@Controller
@RequestMapping("/chef/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("tags", tagService.findAll());

        return "chef/tags/index";
    }

    @GetMapping("/new")
    public String createForm(Model model) {

        model.addAttribute("tagForm", new TagFormDto());

        return "chef/tags/form";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("tagForm") TagFormDto dto,
            BindingResult result,
            RedirectAttributes redirect
    ) {

        if (result.hasErrors()) {
            return "chef/tags/form";
        }

        try {
            tagService.create(dto);

        } catch (IllegalArgumentException ex) {

            result.rejectValue(
                    "name", "tag.invalid", ex.getMessage()
            );

            return "chef/tags/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "tag.conflict",
                    "Tag sa nepodarilo uložiť."
            );

            return "chef/tags/form";
        }

        redirect.addFlashAttribute(
                "success", "Tag bol pridaný."
        );

        return "redirect:/chef/tags";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable("id") Long id,
            Model model
    ) {

        model.addAttribute("tagId", id);
        model.addAttribute("tagForm", tagService.getForm(id));

        return "chef/tags/form";
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("tagForm") TagFormDto dto,
            BindingResult result,
            Model model,
            RedirectAttributes redirect
    ) {

        model.addAttribute("tagId", id);

        if (result.hasErrors()) {
            return "chef/tags/form";
        }

        try {
            tagService.update(id, dto);

        } catch (IllegalArgumentException ex) {

            result.rejectValue(
                    "name", "tag.invalid", ex.getMessage()
            );

            return "chef/tags/form";

        } catch (DataIntegrityViolationException ex) {

            result.reject(
                    "tag.conflict",
                    "Tag sa nepodarilo uložiť."
            );

            return "chef/tags/form";
        }

        redirect.addFlashAttribute(
                "success", "Tag bol upravený."
        );

        return "redirect:/chef/tags";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(
            @PathVariable("id") Long id,
            RedirectAttributes redirect
    ) {

        tagService.deactivate(id);

        redirect.addFlashAttribute(
                "success", "Tag bol vyradený."
        );

        return "redirect:/chef/tags";
    }

    @PostMapping("/{id}/restore")
    public String restore(
            @PathVariable("id") Long id,
            RedirectAttributes redirect
    ) {

        tagService.restore(id);

        redirect.addFlashAttribute(
                "success", "Tag bol opäť aktivovaný."
        );

        return "redirect:/chef/tags";
    }
}