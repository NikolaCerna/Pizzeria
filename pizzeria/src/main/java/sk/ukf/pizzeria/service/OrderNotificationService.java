package sk.ukf.pizzeria.service;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.CustomerOrderUpdateDto;
import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.repository.OrderRepository;
import sk.ukf.pizzeria.repository.OrderStatusHistoryRepository;

import java.util.List;

@Service
public class OrderNotificationService {
    private final CurrentUserService currentUserService;
    private final OrderRepository orders;
    private final OrderStatusHistoryRepository history;

    public OrderNotificationService(OrderRepository orders, OrderStatusHistoryRepository history,
                                    CurrentUserService currentUserService) {
        this.orders = orders;
        this.currentUserService = currentUserService;
        this.history = history;
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @Transactional(readOnly = true)
    public List<CustomerOrderUpdateDto> customerLatestUpdates() {
        return history.findLatestCustomerUpdates(currentUserService.getCurrentUserId());
    }

    @PreAuthorize("hasRole('COURIER')")
    @Transactional(readOnly = true)
    public long availableDeliveries() {
        return orders.countAvailableDeliveries();
    }



    @PreAuthorize("hasRole('CHEF')")
    @Transactional(readOnly = true)
    public long availableKitchenOrders() {
        return orders.countByStatusAndCookIsNullAndDeletedAtIsNull(
                OrderStatus.NEW
        );
    }
}