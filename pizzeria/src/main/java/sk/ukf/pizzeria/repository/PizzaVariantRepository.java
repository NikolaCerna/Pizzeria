package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import sk.ukf.pizzeria.entity.PizzaVariant;

import java.util.List;
import java.util.Optional;

public interface PizzaVariantRepository
        extends JpaRepository<PizzaVariant, Long> {

    @EntityGraph(attributePaths = {"pizzaSize"})
    List<PizzaVariant> findAllByPizzaId(Long pizzaId);

    @EntityGraph(attributePaths = {"pizzaSize"})
    List<PizzaVariant>
    findAllByPizzaIdAndActiveTrueAndPizzaSizeActiveTrueAndPizzaSizeDeletedAtIsNull(
            Long pizzaId
    );

    Optional<PizzaVariant> findByPizzaIdAndPizzaSizeId(
            Long pizzaId,
            Long pizzaSizeId
    );

    @EntityGraph(attributePaths = {"pizza", "pizzaSize"})
    Optional<PizzaVariant> findByIdAndActiveTrue(Long id);
}