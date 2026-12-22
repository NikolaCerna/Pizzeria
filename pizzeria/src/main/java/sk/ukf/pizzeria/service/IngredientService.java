package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.IngredientFormDto;
import sk.ukf.pizzeria.entity.Ingredient;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.IngredientRepository;
import sk.ukf.pizzeria.repository.PizzaRepository;

import java.util.List;

@Service
@PreAuthorize("hasRole('CHEF')")
@Transactional(readOnly = true)
public class IngredientService {

    private final IngredientRepository ingredientRepository;
    private final PizzaRepository pizzaRepository;

    public IngredientService(
            IngredientRepository ingredientRepository,
            PizzaRepository pizzaRepository
    ) {
        this.ingredientRepository = ingredientRepository;
        this.pizzaRepository = pizzaRepository;
    }

    public List<Ingredient> findAll() {
        return ingredientRepository.findAll(
                Sort.by("name").ascending()
        );
    }

    private Ingredient findById(Long id) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ingrediencia nebola nájdená."
                ));
    }

    public IngredientFormDto getForm(Long id) {

        Ingredient ingredient = findById(id);

        IngredientFormDto dto = new IngredientFormDto();
        dto.setName(ingredient.getName());
        dto.setPrice(ingredient.getPrice());
        dto.setBase(ingredient.isBase());
        dto.setVegetarian(ingredient.isVegetarian());
        dto.setVegan(ingredient.isVegan());

        return dto;
    }

    @Transactional
    public void create(IngredientFormDto dto) {

        String name = dto.getName().trim();

        if (ingredientRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException(
                    "Ingrediencia s týmto názvom už existuje."
            );
        }

        Ingredient ingredient = new Ingredient();

        ingredient.setName(name);
        ingredient.setPrice(dto.getPrice());
        ingredient.setBase(dto.isBase());
        ingredient.setVegetarian(
                dto.isVegetarian() || dto.isVegan()
        );
        ingredient.setVegan(dto.isVegan());
        ingredient.setActive(true);

        ingredientRepository.saveAndFlush(ingredient);
    }

    @Transactional
    public void update(Long id, IngredientFormDto dto) {

        Ingredient ingredient = findById(id);
        String name = dto.getName().trim();

        if (ingredientRepository
                .existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException(
                    "Ingrediencia s týmto názvom už existuje."
            );
        }

        if (ingredient.isBase() != dto.isBase()
                && pizzaRepository.existsByIngredients_Id(id)) {

            throw new IllegalArgumentException(
                    "Typ ingrediencie nemožno zmeniť, pretože je priradená k pizze."
            );
        }

        ingredient.setName(name);
        ingredient.setPrice(dto.getPrice());
        ingredient.setBase(dto.isBase());
        ingredient.setVegetarian(
                dto.isVegetarian() || dto.isVegan()
        );
        ingredient.setVegan(dto.isVegan());

        ingredientRepository.saveAndFlush(ingredient);
    }

    @Transactional
    public void deactivate(Long id) {
        Ingredient ingredient = findById(id);
        ingredient.softDelete();
    }

    @Transactional
    public void restore(Long id) {
        Ingredient ingredient = findById(id);
        ingredient.restore();
    }
}