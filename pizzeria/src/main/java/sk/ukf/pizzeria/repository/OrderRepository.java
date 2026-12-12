package sk.ukf.pizzeria.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sk.ukf.pizzeria.dto.CustomerOrderSummaryDto;
import sk.ukf.pizzeria.entity.Order;
import sk.ukf.pizzeria.enums.OrderStatus;

import java.util.Collection;
import java.util.Optional;

public interface OrderRepository
        extends JpaRepository<Order, Long> {

    Page<CustomerOrderSummaryDto> findAllByCustomerIdAndDeletedAtIsNullAndOrderNumberContainingIgnoreCase(
            Long customerId, String orderNumber, Pageable pageable);

    Page<CustomerOrderSummaryDto> findAllByCustomerIdAndDeletedAtIsNullAndStatusAndOrderNumberContainingIgnoreCase(
            Long customerId, OrderStatus status, String orderNumber, Pageable pageable);

    // Default ordering is evaluated by the database before pagination.
    @Query(value = """
            SELECT new sk.ukf.pizzeria.dto.CustomerOrderSummaryDto(
                o.id, o.orderNumber, o.createdAt, o.status, o.totalPrice)
            FROM Order o
            WHERE o.customer.id = :customerId AND o.deletedAt IS NULL
              AND (:status IS NULL OR o.status = :status)
              AND (:search = '' OR LOCATE(LOWER(:search), LOWER(o.orderNumber)) > 0)
            ORDER BY CASE
                WHEN o.status = sk.ukf.pizzeria.enums.OrderStatus.CANCELLED THEN 2
                WHEN o.status = sk.ukf.pizzeria.enums.OrderStatus.DELIVERED THEN 1
                ELSE 0 END, o.createdAt DESC, o.id DESC
            """, countQuery = """
            SELECT COUNT(o) FROM Order o
            WHERE o.customer.id = :customerId AND o.deletedAt IS NULL
              AND (:status IS NULL OR o.status = :status)
              AND (:search = '' OR LOCATE(LOWER(:search), LOWER(o.orderNumber)) > 0)
            """)
    Page<CustomerOrderSummaryDto> findPrioritizedCustomerOrders(
            @Param("customerId") Long customerId,
            @Param("status") OrderStatus status,
            @Param("search") String search,
            Pageable pageable);

    // Lock the order itself so cancellation and future staff transitions can be serialized.
    @Query(value = "SELECT * FROM `order` WHERE id = :id AND customer_id = :customerId "
            + "AND deleted_at IS NULL FOR UPDATE", nativeQuery = true)
    Optional<Order> findOwnOrderForUpdate(@Param("id") Long id,
                                          @Param("customerId") Long customerId);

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

    Page<Order> findAllByStatusAndCookIsNullAndDeletedAtIsNullAndOrderNumberContainingIgnoreCase(
            OrderStatus status,
            String orderNumber,
            Pageable pageable
    );

    Page<Order> findAllByCookIdAndStatusInAndDeletedAtIsNullAndOrderNumberContainingIgnoreCase(
            Long cookId,
            Collection<OrderStatus> statuses,
            String orderNumber,
            Pageable pageable
    );

    @Query(value = """
        SELECT * FROM `order`
        WHERE id = :id
        AND deleted_at IS NULL
        FOR UPDATE
        """, nativeQuery = true)
    Optional<Order> findChefOrderForUpdate(@Param("id") Long id);
}