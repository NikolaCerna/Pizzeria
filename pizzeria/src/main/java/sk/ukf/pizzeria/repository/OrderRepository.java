package sk.ukf.pizzeria.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import sk.ukf.pizzeria.entity.Order;
import sk.ukf.pizzeria.enums.OrderStatus;

import java.util.Optional;

public interface OrderRepository
        extends JpaRepository<Order, Long> {

    boolean existsByOrderNumber(String orderNumber);

    Optional<Order> findByIdAndCustomerIdAndDeletedAtIsNull(
            Long id,
            Long customerId
    );

    Page<Order> findAllByCustomerIdAndDeletedAtIsNull(
            Long customerId,
            Pageable pageable
    );

    Page<Order> findAllByStatusAndCookIsNullAndDeletedAtIsNull(
            OrderStatus status,
            Pageable pageable
    );

    Page<Order> findAllByCookIdAndStatusAndDeletedAtIsNull(
            Long cookId,
            OrderStatus status,
            Pageable pageable
    );

    Page<Order> findAllByStatusAndCourierIsNullAndDeletedAtIsNull(
            OrderStatus status,
            Pageable pageable
    );

    Page<Order> findAllByCourierIdAndStatusAndDeletedAtIsNull(
            Long courierId,
            OrderStatus status,
            Pageable pageable
    );

    Optional<Order> findByIdAndCookIdAndDeletedAtIsNull(
            Long id,
            Long cookId
    );

    Optional<Order> findByIdAndCourierIdAndDeletedAtIsNull(
            Long id,
            Long courierId
    );

    long countByStatusAndCookIsNullAndDeletedAtIsNull(
            OrderStatus status
    );
}