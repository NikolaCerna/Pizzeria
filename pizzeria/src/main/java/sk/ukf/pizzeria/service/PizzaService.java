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
import sk.ukf.pizzeria.entity.PizzaVariant;
import sk.ukf.pizzeria.entity.Ingredient;
import sk.ukf.pizzeria.entity.Tag;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.PizzaRepository;
import sk.ukf.pizzeria.repository.PizzaVariantRepository;
import sk.ukf.pizzeria.repository.TagRepository;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Transactional(readOnly = true)
public class PizzaService {

    private static final int PAGE_SIZE = 6;
    private static final String PLACEHOLDER_IMAGE = "/images/pizza-placeholder.svg";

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
                        : escapeLike(search.trim());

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

        Page<Pizza> pizzas = pizzaRepository.searchAvailablePizzas(
                normalizedSearch,
                tagId,
                pageable
        );

        Map<Long, List<PizzaVariant>> variantsByPizza = loadMenuRelations(pizzas.getContent());

        // Page.map keeps the original database order and pagination metadata.
        return pizzas.map(pizza -> mapToDto(
                pizza,
                variantsByPizza.getOrDefault(pizza.getId(), List.of())
        ));
    }

    // Treat %, _ and the escape character as ordinary search input, not wildcards.
    private String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    public List<String> getSearchSuggestions(String search, Long tagId) {
        if (search == null || search.isBlank() || search.trim().length() > 45) {
            return List.of();
        }

        String normalized = normalizeForSuggestion(search);
        if (normalized.length() < 3) {
            return List.of();
        }

        int maxDistance = normalized.length() <= 4 ? 1
                : normalized.length() <= 8 ? 2 : 3;

        return Stream.concat(
                        pizzaRepository.findSuggestionNames(tagId).stream(),
                        pizzaRepository.findSuggestionIngredientNames(tagId).stream()
                )
                .distinct()
                .map(name -> new SearchMatch(name,
                        suggestionDistance(normalized, normalizeForSuggestion(name), maxDistance)))
                .filter(match -> match.distance() <= maxDistance)
                .sorted(Comparator.comparingInt(SearchMatch::distance)
                        .thenComparing(SearchMatch::name, String.CASE_INSENSITIVE_ORDER))
                .limit(3)
                .map(SearchMatch::name)
                .toList();
    }

    private record SearchMatch(String name, int distance) {
    }

    // Compare the full name and prefixes starting at a word boundary.
    // This also recognizes a misspelled part of a longer name (quatro -> Quattro Formaggi).
    private int suggestionDistance(String search, String name, int maxDistance) {
        int best = editDistance(search, name);
        for (int start = 0; start < name.length(); start++) {
            if (start > 0 && name.charAt(start - 1) != ' ') {
                continue;
            }

            int minLength = Math.max(3, search.length() - maxDistance);
            int maxLength = Math.min(name.length() - start, search.length() + maxDistance);
            for (int length = minLength; length <= maxLength; length++) {
                String prefix = name.substring(start, start + length).stripTrailing();
                if (prefix.length() >= 3) {
                    best = Math.min(best, editDistance(search, prefix));
                }
            }
        }
        return best;
    }

    private String normalizeForSuggestion(String value) {
        return Normalizer.normalize(value.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("\\s+", " ");
    }

    // Levenshtein distance: insertion, deletion or replacement of a character.
    private int editDistance(String first, String second) {
        int[] previous = new int[second.length() + 1];
        for (int j = 0; j <= second.length(); j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= first.length(); i++) {
            int[] current = new int[second.length() + 1];
            current[0] = i;
            for (int j = 1; j <= second.length(); j++) {
                int cost = first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1),
                        previous[j - 1] + cost);
            }
            previous = current;
        }
        return previous[second.length()];
    }

    public PizzaDto getPizzaDetail(String slug) {

        Pizza pizza = pizzaRepository
                .findBySlugAndAvailableTrueAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pizza nebola nájdená."
                ));

        Map<Long, List<PizzaVariant>> variantsByPizza = loadMenuRelations(List.of(pizza));
        return mapToDto(pizza, variantsByPizza.getOrDefault(pizza.getId(), List.of()));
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

    private Map<Long, List<PizzaVariant>> loadMenuRelations(List<Pizza> pizzas) {
        if (pizzas.isEmpty()) {
            return Map.of();
        }

        List<Long> pizzaIds = pizzas.stream()
                .map(Pizza::getId)
                .toList();

        // All queries run in the same read-only transaction and persistence context.
        // The entity graphs initialize collections on the already managed pizzas.
        // Separate queries avoid multiplying ingredients by tags and variants.
        pizzaRepository.findWithIngredientsByIds(pizzaIds);
        pizzaRepository.findWithTagsByIds(pizzaIds);

        return pizzaVariantRepository.findAvailableByPizzaIds(pizzaIds)
                .stream()
                .collect(Collectors.groupingBy(variant -> variant.getPizza().getId()));
    }

    private PizzaDto mapToDto(Pizza pizza, List<PizzaVariant> availableVariants) {
        boolean hasUnavailableIngredients = pizza.getIngredients().stream()
                .anyMatch(ingredient -> !ingredient.isActive() || ingredient.getDeletedAt() != null);

        // Do not hide ingredients that are still assigned to the recipe.
        // A pizza with an unavailable ingredient cannot currently be offered for purchase.
        List<PizzaVariantDto> variants = hasUnavailableIngredients
                ? List.of()
                : availableVariants.stream()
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
                imagePathOrPlaceholder(pizza.getImagePath()),
                minPrice,
                ingredients,
                tags,
                variants,
                hasUnavailableIngredients
        );
    }

    private String imagePathOrPlaceholder(String imagePath) {
        return imagePath == null || imagePath.isBlank()
                ? PLACEHOLDER_IMAGE
                : imagePath;
    }
}