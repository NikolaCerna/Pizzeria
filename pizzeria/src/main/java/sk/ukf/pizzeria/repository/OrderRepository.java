package sk.ukf.pizzeria.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sk.ukf.pizzeria.dto.CustomerOrderSummaryDto;
import sk.ukf.pizzeria.dto.CourierOrderSummaryDto;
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

    Page<CustomerOrderSummaryDto> findAllByCustomerIdAndDeletedAtIsNullAndStatusInAndOrderNumberContainingIgnoreCase(
            Long customerId, Collection<OrderStatus> statuses, String orderNumber, Pageable pageable);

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

    // Only the requested page is loaded; no per-order address or payment lookups.
    @Query(value = """
            SELECT new sk.ukf.pizzeria.dto.CourierOrderSummaryDto(
                o.id, o.orderNumber, o.createdAt, o.status, o.totalPrice,
                a.city, a.street, a.houseNumber, o.paymentMethod, o.paidAt,
                a.postalCode, a.country, SUM(i.quantity))
            FROM Order o LEFT JOIN o.address a LEFT JOIN o.courier c LEFT JOIN o.items i
            WHERE o.deletedAt IS NULL AND o.status = :status
              AND ((:courierId IS NULL AND c.id IS NULL) OR c.id = :courierId)
              AND (:courierId IS NOT NULL OR (a.city IS NOT NULL
                   AND (o.paymentMethod <> sk.ukf.pizzeria.enums.PaymentMethod.CARD OR o.paidAt IS NOT NULL)))
              AND (:search = '' OR LOCATE(LOWER(:search), LOWER(o.orderNumber)) > 0
                   OR LOCATE(LOWER(:search), LOWER(a.city)) > 0
                   OR LOCATE(LOWER(:search), LOWER(a.street)) > 0)
            GROUP BY o.id, o.orderNumber, o.createdAt, o.status, o.totalPrice,
                     a.city, a.street, a.houseNumber, o.paymentMethod, o.paidAt,
                     a.postalCode, a.country
            """, countQuery = """
            SELECT COUNT(o) FROM Order o LEFT JOIN o.address a LEFT JOIN o.courier c
            WHERE o.deletedAt IS NULL AND o.status = :status
              AND ((:courierId IS NULL AND c.id IS NULL) OR c.id = :courierId)
              AND (:courierId IS NOT NULL OR (a.city IS NOT NULL
                   AND (o.paymentMethod <> sk.ukf.pizzeria.enums.PaymentMethod.CARD OR o.paidAt IS NOT NULL)))
              AND (:search = '' OR LOCATE(LOWER(:search), LOWER(o.orderNumber)) > 0
                   OR LOCATE(LOWER(:search), LOWER(a.city)) > 0
                   OR LOCATE(LOWER(:search), LOWER(a.street)) > 0)
            """)
    Page<CourierOrderSummaryDto> findCourierOrders(@Param("status") OrderStatus status,
                                                   @Param("courierId") Long courierId,
                                                   @Param("search") String search,
                                                   Pageable pageable);

    // Share this row-lock convention with chef transitions and customer cancellation.
    @Query(value = "SELECT * FROM `order` WHERE id = :id AND deleted_at IS NULL FOR UPDATE",
            nativeQuery = true)
    Optional<Order> findOrderForUpdate(@Param("id") Long id);

    @Query("""
            SELECT COUNT(o) FROM Order o JOIN o.address a
            WHERE o.deletedAt IS NULL AND o.status = sk.ukf.pizzeria.enums.OrderStatus.READY
              AND o.courier IS NULL AND a.city IS NOT NULL
              AND (o.paymentMethod <> sk.ukf.pizzeria.enums.PaymentMethod.CARD OR o.paidAt IS NOT NULL)
            """)
    long countAvailableDeliveries();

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