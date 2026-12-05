package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import sk.ukf.pizzeria.entity.OrderStatusHistory;

import java.util.List;

public interface OrderStatusHistoryRepository
        extends JpaRepository<OrderStatusHistory, Long> {

    @EntityGraph(attributePaths = {
            "changedBy",
            "changedBy.profile"
    })
    List<OrderStatusHistory>
    findAllByOrderIdOrderByChangedAtAscIdAsc(Long orderId);
}