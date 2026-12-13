package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import sk.ukf.pizzeria.dto.CustomerOrderUpdateDto;
import sk.ukf.pizzeria.entity.OrderStatusHistory;

import java.util.List;
import java.time.LocalDateTime;

public interface OrderStatusHistoryRepository
        extends JpaRepository<OrderStatusHistory, Long> {

    @Query("""
            SELECT new sk.ukf.pizzeria.dto.CustomerOrderUpdateDto(h.order.id, h.id, h.orderStatus)
            FROM OrderStatusHistory h LEFT JOIN h.changedBy actor
            WHERE h.order.customer.id = :customerId AND h.order.deletedAt IS NULL
              AND h.customerSeenAt IS NULL
              AND h.orderStatus <> sk.ukf.pizzeria.enums.OrderStatus.NEW
              AND (actor.id IS NULL OR actor.id <> :customerId)
            AND h.id = (SELECT MAX(lastEvent.id) FROM OrderStatusHistory lastEvent
                          WHERE lastEvent.order.id = h.order.id)
            ORDER BY h.id DESC
            """)
    List<CustomerOrderUpdateDto> findLatestCustomerUpdates(@Param("customerId") Long customerId);

    @Modifying
    @Query("""
            UPDATE OrderStatusHistory h SET h.customerSeenAt = :seenAt
            WHERE h.id = :eventId AND h.customerSeenAt IS NULL
              AND h.order.id IN (SELECT o.id FROM Order o
                  WHERE o.id = :orderId AND o.customer.id = :customerId AND o.deletedAt IS NULL)
            """)
    int markCustomerSeen(@Param("orderId") Long orderId, @Param("eventId") Long eventId,
                         @Param("customerId") Long customerId, @Param("seenAt") LocalDateTime seenAt);

    @EntityGraph(attributePaths = {
            "changedBy",
            "changedBy.profile"
    })
    List<OrderStatusHistory>
    findAllByOrderIdOrderByChangedAtAscIdAsc(Long orderId);
}