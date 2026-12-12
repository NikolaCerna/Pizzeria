package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sk.ukf.pizzeria.entity.OrderStatusHistory;

import java.util.List;

public interface OrderStatusHistoryRepository
        extends JpaRepository<OrderStatusHistory, Long> {

    @Query("""
            SELECT COUNT(DISTINCT h.order.id) FROM OrderStatusHistory h LEFT JOIN h.changedBy actor
            WHERE h.order.customer.id = :customerId AND h.order.deletedAt IS NULL
              AND h.id > :afterId
              AND h.orderStatus <> sk.ukf.pizzeria.enums.OrderStatus.NEW
              AND (actor.id IS NULL OR actor.id <> :customerId)
            """)
    long countCustomerUpdates(@Param("customerId") Long customerId, @Param("afterId") long afterId);

    @Query("""
            SELECT MAX(h.id) FROM OrderStatusHistory h LEFT JOIN h.changedBy actor
            WHERE h.order.customer.id = :customerId AND h.order.deletedAt IS NULL
              AND h.orderStatus <> sk.ukf.pizzeria.enums.OrderStatus.NEW
              AND (actor.id IS NULL OR actor.id <> :customerId)
            """)
    Long latestCustomerUpdate(@Param("customerId") Long customerId);

    @EntityGraph(attributePaths = {
            "changedBy",
            "changedBy.profile"
    })
    List<OrderStatusHistory>
    findAllByOrderIdOrderByChangedAtAscIdAsc(Long orderId);
}