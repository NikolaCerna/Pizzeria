package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import sk.ukf.pizzeria.dto.ManagedPizzaDto;
import sk.ukf.pizzeria.dto.PizzaFormDto;
import sk.ukf.pizzeria.dto.PizzaVariantFormDto;
import sk.ukf.pizzeria.entity.*;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.*;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

@Service
@PreAuthorize("hasRole('CHEF')")
@Transactional(readOnly = true)
public class PizzaManagementService {

    private static final int PAGE_SIZE = 6;

    private final PizzaRepository pizzaRepository;
    private final PizzaVariantRepository pizzaVariantRepository;
    private final IngredientRepository ingredientRepository;
    private final TagRepository tagRepository;
    private final PizzaSizeRepository pizzaSizeRepository;
    private final PizzaImageService pizzaImageService;

    public PizzaManagementService(
            PizzaRepository pizzaRepository,
            PizzaVariantRepository pizzaVariantRepository,
            IngredientRepository ingredientRepository,
            TagRepository tagRepository,
            PizzaSizeRepository pizzaSizeRepository,
            PizzaImageService pizzaImageService
    ) {
        this.pizzaRepository = pizzaRepository;
        this.pizzaVariantRepository = pizzaVariantRepository;
        this.ingredientRepository = ingredientRepository;
        this.tagRepository = tagRepository;
        this.pizzaSizeRepository = pizzaSizeRepository;
        this.pizzaImageService = pizzaImageService;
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

    private Pizza findById(Long id) {

        return pizzaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pizza nebola nájdená."
                ));
    }

    public List<Ingredient> getBaseIngredients() {

        return ingredientRepository
                .findAll(Sort.by("name").ascending())
                .stream()
                .filter(Ingredient::isBase)
                .toList();
    }

    public List<Ingredient> getRegularIngredients() {

        return ingredientRepository
                .findAll(Sort.by("name").ascending())
                .stream()
                .filter(ingredient -> !ingredient.isBase())
                .toList();
    }

    public List<Tag> getTags() {

        return tagRepository.findAll(
                Sort.by("name").ascending()
        );
    }

    public List<PizzaSize> getSizes() {

        return pizzaSizeRepository.findAll(
                Sort.by("centimetres").ascending()
        );
    }

    public PizzaFormDto getNewForm() {

        PizzaFormDto dto = new PizzaFormDto();

        List<PizzaVariantFormDto> variants =
                new ArrayList<>();

        for (PizzaSize size : getSizes()) {

            if (!size.isActive()
                    || size.getDeletedAt() != null) {
                continue;
            }

            PizzaVariantFormDto variant =
                    new PizzaVariantFormDto();

            variant.setSizeId(size.getId());
            variant.setActive(false);

            variants.add(variant);
        }

        dto.setVariants(variants);

        return dto;
    }

    public PizzaFormDto getEditForm(Long id) {

        Pizza pizza = findById(id);

        if (pizza.getDeletedAt() != null) {
            throw new IllegalArgumentException(
                    "Vyradenú pizzu je potrebné najprv obnoviť."
            );
        }

        PizzaFormDto dto = new PizzaFormDto();

        dto.setName(pizza.getName());
        dto.setAvailable(pizza.isAvailable());

        for (Ingredient ingredient : pizza.getIngredients()) {

            if (ingredient.isBase()) {
                dto.setBaseIngredientId(ingredient.getId());
            } else {
                dto.getIngredientIds().add(ingredient.getId());
            }
        }

        dto.setTagIds(
                pizza.getTags()
                        .stream()
                        .map(Tag::getId)
                        .collect(Collectors.toCollection(
                                ArrayList::new
                        ))
        );

        Map<Long, PizzaVariant> existingVariants =
                pizzaVariantRepository.findAllByPizzaId(id)
                        .stream()
                        .collect(Collectors.toMap(
                                variant -> variant.getPizzaSize().getId(),
                                variant -> variant
                        ));

        List<PizzaVariantFormDto> variants =
                new ArrayList<>();

        for (PizzaSize size : getSizes()) {

            PizzaVariant existing =
                    existingVariants.get(size.getId());

            if (existing == null
                    && (!size.isActive()
                    || size.getDeletedAt() != null)) {
                continue;
            }

            PizzaVariantFormDto variant =
                    new PizzaVariantFormDto();

            variant.setSizeId(size.getId());

            if (existing != null) {

                variant.setActive(existing.isActive());
                variant.setPrice(existing.getPrice());
                variant.setWeightGrams(
                        existing.getWeightGrams()
                );
            }

            variants.add(variant);
        }

        dto.setVariants(variants);

        return dto;
    }

    @Transactional
    public void create(PizzaFormDto dto, MultipartFile image) {

        String name = dto.getName().trim();

        if (pizzaRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException(
                    "Pizza s týmto názvom už existuje."
            );
        }

        Pizza pizza = new Pizza();

        pizza.setName(name);
        pizza.setSlug(generateUniqueSlug(name));
        pizza.setImagePath("/images/pizza-placeholder.svg");
        pizza.setAvailable(dto.isAvailable());

        updateIngredients(pizza, dto);
        updateTags(pizza, dto);
        updateVariants(pizza, dto);

        if (image != null && !image.isEmpty()) {
            pizza.setImagePath(
                    pizzaImageService.store(image)
            );
        }

        pizzaRepository.saveAndFlush(pizza);
    }

    @Transactional
    public void update(Long id, PizzaFormDto dto, MultipartFile image) {

        Pizza pizza = findById(id);

        if (pizza.getDeletedAt() != null) {
            throw new IllegalArgumentException(
                    "Vyradenú pizzu je potrebné najprv obnoviť."
            );
        }

        String name = dto.getName().trim();

        if (pizzaRepository
                .existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException(
                    "Pizza s týmto názvom už existuje."
            );
        }

        pizza.setName(name);
        pizza.setAvailable(dto.isAvailable());

        updateIngredients(pizza, dto);
        updateTags(pizza, dto);
        updateVariants(pizza, dto);

        if (image != null && !image.isEmpty()) {
            pizza.setImagePath(
                    pizzaImageService.store(image)
            );
        }

        pizzaRepository.saveAndFlush(pizza);
    }

    private void updateIngredients(
            Pizza pizza,
            PizzaFormDto dto
    ) {

        Ingredient base = ingredientRepository
                .findById(dto.getBaseIngredientId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Vybraný základ neexistuje."
                ));

        if (!base.isBase()) {
            throw new IllegalArgumentException(
                    "Vybraná ingrediencia nie je základom pizze."
            );
        }

        Set<Long> previousIds =
                pizza.getIngredients()
                        .stream()
                        .map(Ingredient::getId)
                        .collect(Collectors.toSet());

        validateIngredientAvailability(base, previousIds);

        Set<Long> selectedIds =
                new HashSet<>(dto.getIngredientIds());

        List<Ingredient> selectedIngredients =
                ingredientRepository.findAllById(selectedIds);

        if (selectedIngredients.size() != selectedIds.size()) {
            throw new IllegalArgumentException(
                    "Niektorá z vybraných ingrediencií neexistuje."
            );
        }

        for (Ingredient ingredient : selectedIngredients) {

            if (ingredient.isBase()) {
                throw new IllegalArgumentException(
                        "Pizza môže obsahovať iba jeden základ."
                );
            }

            validateIngredientAvailability(
                    ingredient, previousIds
            );
        }

        pizza.getIngredients().clear();

        pizza.addIngredient(base);

        for (Ingredient ingredient : selectedIngredients) {
            pizza.addIngredient(ingredient);
        }
    }

    private void validateIngredientAvailability(
            Ingredient ingredient,
            Set<Long> previousIds
    ) {

        boolean unavailable =
                !ingredient.isActive()
                        || ingredient.getDeletedAt() != null;

        if (unavailable
                && !previousIds.contains(ingredient.getId())) {

            throw new IllegalArgumentException(
                    "Ingrediencia " + ingredient.getName()
                            + " je momentálne vyradená."
            );
        }
    }

    private void updateTags(
            Pizza pizza,
            PizzaFormDto dto
    ) {

        Set<Long> previousIds =
                pizza.getTags()
                        .stream()
                        .map(Tag::getId)
                        .collect(Collectors.toSet());

        Set<Long> selectedIds =
                new HashSet<>(dto.getTagIds());

        List<Tag> selectedTags =
                tagRepository.findAllById(selectedIds);

        if (selectedTags.size() != selectedIds.size()) {
            throw new IllegalArgumentException(
                    "Niektorý z vybraných tagov neexistuje."
            );
        }

        for (Tag tag : selectedTags) {

            boolean unavailable =
                    !tag.isActive()
                            || tag.getDeletedAt() != null;

            if (unavailable
                    && !previousIds.contains(tag.getId())) {

                throw new IllegalArgumentException(
                        "Tag " + tag.getName()
                                + " je momentálne vyradený."
                );
            }
        }

        pizza.getTags().clear();

        for (Tag tag : selectedTags) {
            pizza.addTag(tag);
        }
    }

    private void updateVariants(
            Pizza pizza,
            PizzaFormDto dto
    ) {

        Map<Long, PizzaVariant> existingVariants =
                pizza.getVariants()
                        .stream()
                        .collect(Collectors.toMap(
                                variant -> variant.getPizzaSize().getId(),
                                variant -> variant
                        ));

        Set<Long> processedSizes = new HashSet<>();

        int availableVariantCount = 0;

        for (PizzaVariantFormDto row : dto.getVariants()) {

            if (!processedSizes.add(row.getSizeId())) {
                throw new IllegalArgumentException(
                        "Rovnaká veľkosť bola zadaná viackrát."
                );
            }

            PizzaSize size = pizzaSizeRepository
                    .findById(row.getSizeId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Vybraná veľkosť neexistuje."
                    ));

            PizzaVariant existing =
                    existingVariants.get(size.getId());

            boolean sizeAvailable =
                    size.isActive()
                            && size.getDeletedAt() == null;

            if (!sizeAvailable) {

                if (existing == null && row.isActive()) {
                    throw new IllegalArgumentException(
                            "Vyradenú veľkosť nemožno pridať."
                    );
                }

                // Dočasne vyradená veľkosť nemení stav variantu.
                continue;
            }

            if (!row.isActive()) {

                if (existing != null) {
                    existing.setActive(false);
                }

                continue;
            }

            if (row.getPrice() == null
                    || row.getPrice().compareTo(
                    BigDecimal.ZERO) <= 0) {

                throw new IllegalArgumentException(
                        "Zadajte platnú cenu pre veľkosť "
                                + size.getName() + "."
                );
            }

            if (row.getWeightGrams() == null
                    || row.getWeightGrams() <= 0) {

                throw new IllegalArgumentException(
                        "Zadajte hmotnosť pre veľkosť "
                                + size.getName() + "."
                );
            }

            PizzaVariant variant = existing;

            if (variant == null) {

                variant = new PizzaVariant();

                variant.setPizzaSize(size);

                pizza.addVariant(variant);
            }

            variant.setPrice(row.getPrice());
            variant.setWeightGrams(row.getWeightGrams());
            variant.setActive(true);

            availableVariantCount++;
        }

        for (PizzaVariant variant : pizza.getVariants()) {

            PizzaSize size = variant.getPizzaSize();

            if (size.isActive()
                    && size.getDeletedAt() == null
                    && !processedSizes.contains(size.getId())) {

                variant.setActive(false);
            }
        }

        if (pizza.getId() == null
                && availableVariantCount == 0) {

            throw new IllegalArgumentException(
                    "Pizza musí mať aspoň jeden aktívny variant."
            );
        }
    }

    private String generateUniqueSlug(String name) {

        String base = Normalizer.normalize(
                        name.trim().toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");

        if (base.isBlank()) {
            base = "pizza";
        }

        String slug = base;
        int counter = 2;

        while (pizzaRepository.existsBySlug(slug)) {
            slug = base + "-" + counter++;
        }

        return slug;
    }

    @Transactional
    public void deactivate(Long id) {

        Pizza pizza = findById(id);

        if (pizza.getDeletedAt() != null) {
            throw new IllegalArgumentException(
                    "Pizza je už vyradená."
            );
        }

        pizza.softDelete();
    }

    @Transactional
    public void restore(Long id) {

        Pizza pizza = findById(id);

        if (pizza.getDeletedAt() == null) {
            throw new IllegalArgumentException(
                    "Pizza nie je vyradená."
            );
        }

        pizza.restore();
    }

    public String getImagePath(Long id) {

        String path = findById(id).getImagePath();

        return path == null || path.isBlank()
                ? "/images/pizza-placeholder.svg"
                : path;
    }
}