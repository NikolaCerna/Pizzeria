package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import sk.ukf.pizzeria.entity.CartItem;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository
        extends JpaRepository<CartItem, Long> {

    @EntityGraph(attributePaths = {
            "pizzaVariant",
            "pizzaVariant.pizza",
            "pizzaVariant.pizzaSize"
    })
    List<CartItem> findAllByUserIdOrderByIdAsc(Long userId);

    Optional<CartItem> findByUserIdAndPizzaVariantId(
            Long userId,
            Long pizzaVariantId
    );

    Optional<CartItem> findByIdAndUserId(
            Long id,
            Long userId
    );

    void deleteAllByUserId(Long userId);
}