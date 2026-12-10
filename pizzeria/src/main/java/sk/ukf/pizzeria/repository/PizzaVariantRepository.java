package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    @EntityGraph(attributePaths = {"pizzaSize"})
    @Query("""
            SELECT v
            FROM PizzaVariant v
            WHERE v.pizza.id IN :pizzaIds
            AND v.active = true
            AND v.pizzaSize.active = true
            AND v.pizzaSize.deletedAt IS NULL
            """)
    List<PizzaVariant> findAvailableByPizzaIds(@Param("pizzaIds") List<Long> pizzaIds);

    Optional<PizzaVariant> findByPizzaIdAndPizzaSizeId(
            Long pizzaId,
            Long pizzaSizeId
    );

    @EntityGraph(attributePaths = {"pizza", "pizzaSize"})
    Optional<PizzaVariant> findByIdAndActiveTrue(Long id);
}