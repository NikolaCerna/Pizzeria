package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    @Query("""
            SELECT COALESCE(SUM(c.quantity), 0)
            FROM CartItem c
            WHERE c.user.id = :userId AND c.user.active = true
                AND c.user.deletedAt IS NULL AND c.user.role.name = 'CUSTOMER'
            """)
    Long sumQuantityByUserId(@Param("userId") Long userId);

    void deleteAllByUserId(Long userId);
}