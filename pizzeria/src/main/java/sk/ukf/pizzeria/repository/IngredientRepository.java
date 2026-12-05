package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sk.ukf.pizzeria.entity.Ingredient;

import java.util.List;

public interface IngredientRepository
        extends JpaRepository<Ingredient, Long> {

    List<Ingredient> findAllByActiveTrueAndDeletedAtIsNullOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}