package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.ManagedPizzaDto;
import sk.ukf.pizzeria.entity.Ingredient;
import sk.ukf.pizzeria.entity.Pizza;
import sk.ukf.pizzeria.entity.PizzaVariant;
import sk.ukf.pizzeria.entity.Tag;
import sk.ukf.pizzeria.repository.PizzaRepository;
import sk.ukf.pizzeria.repository.PizzaVariantRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@PreAuthorize("hasRole('CHEF')")
@Transactional(readOnly = true)
public class PizzaManagementService {

    private static final int PAGE_SIZE = 6;

    private final PizzaRepository pizzaRepository;
    private final PizzaVariantRepository pizzaVariantRepository;

    public PizzaManagementService(
            PizzaRepository pizzaRepository,
            PizzaVariantRepository pizzaVariantRepository
    ) {
        this.pizzaRepository = pizzaRepository;
        this.pizzaVariantRepository = pizzaVariantRepository;
    }

    public Page<ManagedPizzaDto> findAll(
            String search,
            String status,
            int page,
            String sort
    ) {

        String normalizedSearch =
                search == null || search.isBlank()
                        ? null
                        : escapeLike(search.trim());

        String normalizedStatus = switch (
                status == null ? "" : status
                ) {
            case "active" -> "active";
            case "archived" -> "archived";
            default -> "all";
        };

        Sort sorting = switch (
                sort == null ? "" : sort
                ) {
            case "name-desc" -> Sort.by("name").descending();
            case "newest" -> Sort.by("createdAt").descending();
            case "oldest" -> Sort.by("createdAt").ascending();
            default -> Sort.by("name").ascending();
        };

        sorting = sorting.and(
                Sort.by("id").ascending()
        );

        Page<Pizza> pizzas =
                pizzaRepository.searchManagedPizzas(
                        normalizedSearch,
                        normalizedStatus,
                        PageRequest.of(
                                Math.max(0, page),
                                PAGE_SIZE,
                                sorting
                        )
                );

        if (pizzas.isEmpty()) {
            return pizzas.map(
                    pizza -> mapToDto(pizza, List.of())
            );
        }

        List<Long> pizzaIds = pizzas.getContent()
                .stream()
                .map(Pizza::getId)
                .toList();

        pizzaRepository.findWithIngredientsByIds(pizzaIds);
        pizzaRepository.findWithTagsByIds(pizzaIds);

        Map<Long, List<PizzaVariant>> variants =
                pizzaVariantRepository
                        .findAvailableByPizzaIds(pizzaIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                variant -> variant.getPizza().getId()
                        ));

        return pizzas.map(pizza -> mapToDto(
                pizza,
                variants.getOrDefault(
                        pizza.getId(), List.of()
                )
        ));
    }

    private ManagedPizzaDto mapToDto(
            Pizza pizza,
            List<PizzaVariant> variants
    ) {

        List<String> unavailableIngredients =
                pizza.getIngredients()
                        .stream()
                        .filter(ingredient ->
                                !ingredient.isActive()
                                        || ingredient.getDeletedAt() != null
                        )
                        .map(Ingredient::getName)
                        .sorted()
                        .toList();

        boolean archived = pizza.getDeletedAt() != null;

        boolean orderable =
                pizza.isAvailable()
                        && !archived
                        && unavailableIngredients.isEmpty()
                        && !variants.isEmpty();

        BigDecimal minPrice = variants.stream()
                .map(PizzaVariant::getPrice)
                .min(BigDecimal::compareTo)
                .orElse(null);

        List<String> ingredients =
                pizza.getIngredients()
                        .stream()
                        .map(Ingredient::getName)
                        .sorted()
                        .toList();

        List<String> tags =
                pizza.getTags()
                        .stream()
                        .filter(tag ->
                                tag.isActive()
                                        && tag.getDeletedAt() == null
                        )
                        .map(Tag::getName)
                        .sorted()
                        .toList();

        String imagePath =
                pizza.getImagePath() == null
                        || pizza.getImagePath().isBlank()
                        ? "/images/pizza-placeholder.svg"
                        : pizza.getImagePath();

        return new ManagedPizzaDto(
                pizza.getId(),
                pizza.getName(),
                pizza.getSlug(),
                imagePath,
                pizza.isAvailable(),
                archived,
                orderable,
                variants.size(),
                minPrice,
                ingredients,
                unavailableIngredients,
                tags
        );
    }

    private String escapeLike(String value) {

        return value
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}