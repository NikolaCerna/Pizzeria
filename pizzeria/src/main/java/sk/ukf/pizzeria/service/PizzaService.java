package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.PizzaDto;
import sk.ukf.pizzeria.dto.PizzaVariantDto;
import sk.ukf.pizzeria.dto.TagDto;
import sk.ukf.pizzeria.entity.Pizza;
import sk.ukf.pizzeria.entity.Ingredient;
import sk.ukf.pizzeria.entity.Tag;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.PizzaRepository;
import sk.ukf.pizzeria.repository.PizzaVariantRepository;
import sk.ukf.pizzeria.repository.TagRepository;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PizzaService {

    private static final int PAGE_SIZE = 6;

    private final PizzaRepository pizzaRepository;
    private final PizzaVariantRepository pizzaVariantRepository;
    private final TagRepository tagRepository;

    public PizzaService(
            PizzaRepository pizzaRepository,
            PizzaVariantRepository pizzaVariantRepository,
            TagRepository tagRepository
    ) {
        this.pizzaRepository = pizzaRepository;
        this.pizzaVariantRepository = pizzaVariantRepository;
        this.tagRepository = tagRepository;
    }

    public Page<PizzaDto> getMenu(
            String search,
            Long tagId,
            int page,
            String sort
    ) {
        String normalizedSearch =
                search == null || search.isBlank()
                        ? null
                        : search.trim();

        Sort sorting = switch (sort) {
            case "name-desc" -> Sort.by("name").descending();
            case "newest" -> Sort.by("createdAt").descending();
            default -> Sort.by("name").ascending();
        };

        sorting = sorting.and(Sort.by("id").ascending());

        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                PAGE_SIZE,
                sorting
        );

        return pizzaRepository.searchAvailablePizzas(
                normalizedSearch,
                tagId,
                pageable
        ).map(this::mapToDto);
    }

    public PizzaDto getPizzaDetail(String slug) {

        Pizza pizza = pizzaRepository
                .findBySlugAndAvailableTrueAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pizza nebola nájdená."
                ));

        return mapToDto(pizza);
    }

    public List<TagDto> getAvailableTags() {

        return tagRepository
                .findAllByActiveTrueAndDeletedAtIsNullOrderByNameAsc()
                .stream()
                .map(tag -> new TagDto(
                        tag.getId(),
                        tag.getName()
                ))
                .toList();
    }

    private PizzaDto mapToDto(Pizza pizza) {

        List<PizzaVariantDto> variants = pizzaVariantRepository
                .findAllByPizzaIdAndActiveTrueAndPizzaSizeActiveTrueAndPizzaSizeDeletedAtIsNull(
                        pizza.getId()
                )
                .stream()
                .map(variant -> new PizzaVariantDto(
                        variant.getId(),
                        variant.getPizzaSize().getName(),
                        variant.getPizzaSize().getCentimetres(),
                        variant.getWeightGrams(),
                        variant.getPrice()
                ))
                .sorted(Comparator.comparingInt(
                        PizzaVariantDto::centimetres
                ))
                .toList();

        BigDecimal minPrice = variants.stream()
                .map(PizzaVariantDto::price)
                .min(BigDecimal::compareTo)
                .orElse(null);

        List<String> ingredients = pizza.getIngredients()
                .stream()
                .map(Ingredient::getName)
                .sorted()
                .toList();

        List<String> tags = pizza.getTags()
                .stream()
                .filter(tag -> tag.isActive()
                        && tag.getDeletedAt() == null)
                .map(Tag::getName)
                .sorted()
                .toList();

        return new PizzaDto(
                pizza.getId(),
                pizza.getName(),
                pizza.getSlug(),
                pizza.getImagePath(),
                minPrice,
                ingredients,
                tags,
                variants
        );
    }
}