package sk.ukf.pizzeria.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.repository.OrderRepository;
import sk.ukf.pizzeria.repository.OrderStatusHistoryRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

@Service
public class OrderNotificationService {
    private final OrderRepository orders;
    private final OrderStatusHistoryRepository history;

    public OrderNotificationService(OrderRepository orders, OrderStatusHistoryRepository history) {
        this.orders = orders;
        this.history = history;
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @Transactional(readOnly = true)
    public long customerUpdates(long afterId) {
        return history.countCustomerUpdates(currentUserId(), afterId);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @Transactional(readOnly = true)
    public long latestCustomerUpdate() {
        Long id = history.latestCustomerUpdate(currentUserId());
        return id == null ? 0L : id;
    }

    @PreAuthorize("hasRole('COURIER')")
    @Transactional(readOnly = true)
    public long availableDeliveries() {
        return orders.countAvailableDeliveries();
    }

    private Long currentUserId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Prístup bol zamietnutý.");
        }
        return principal.getId();
    }

    @PreAuthorize("hasRole('CHEF')")
    @Transactional(readOnly = true)
    public long availableKitchenOrders() {
        return orders.countByStatusAndCookIsNullAndDeletedAtIsNull(
                OrderStatus.NEW
        );
    }
}