package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.CustomerOrderDetailDto;
import sk.ukf.pizzeria.dto.CustomerOrderSummaryDto;
import sk.ukf.pizzeria.entity.Order;
import sk.ukf.pizzeria.entity.OrderAddress;
import sk.ukf.pizzeria.entity.OrderStatusHistory;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.enums.PaymentMethod;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.OrderRepository;
import sk.ukf.pizzeria.repository.OrderItemRepository;
import sk.ukf.pizzeria.repository.OrderStatusHistoryRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerOrderService {

    private static final int PAGE_SIZE = 6;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CurrentUserService currentUserService;

    public CustomerOrderService(OrderRepository orderRepository,
                                OrderItemRepository orderItemRepository,
                                OrderStatusHistoryRepository historyRepository,
                                CurrentUserService currentUserService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.historyRepository = historyRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public Page<CustomerOrderSummaryDto> getOrderSection(String search, OrderStatus status,
                                                         String sort, int page, boolean history) {
        Long customerId = currentUserService.getCurrentUser("CUSTOMER").getId();
        List<OrderStatus> statuses = history
                ? List.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
                : List.of(OrderStatus.NEW, OrderStatus.IN_PREPARATION, OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY);
        if (status != null) {
            if (!statuses.contains(status)) return Page.empty(PageRequest.of(page, PAGE_SIZE));
            statuses = List.of(status);
        }
        Sort ordering = switch (sort) {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt", "id");
            case "price-asc" -> Sort.by(Sort.Direction.ASC, "totalPrice", "id");
            case "price-desc" -> Sort.by(Sort.Direction.DESC, "totalPrice", "id");
            default -> Sort.by(Sort.Direction.DESC, "createdAt", "id");
        };
        return orderRepository.findAllByCustomerIdAndDeletedAtIsNullAndStatusInAndOrderNumberContainingIgnoreCase(
                customerId, statuses, search, PageRequest.of(page, PAGE_SIZE, ordering));
    }

    @Transactional(readOnly = true)
    public Page<CustomerOrderSummaryDto> getHomeActiveOrders() {
        return getOrderSection("", null, "newest", 0, false);
    }

    @Transactional(readOnly = true)
    public CustomerOrderDetailDto getDetail(Long id) {
        Order order = orderRepository.findByIdAndCustomerIdAndDeletedAtIsNull(id, currentUserService.getCurrentUser("CUSTOMER").getId())
                .orElseThrow(() -> new ResourceNotFoundException("Objednávka sa nenašla."));
        OrderAddress address = order.getAddress();
        String addressText = address == null ? "Adresa nie je evidovaná" : address.getStreet() + " "
                + address.getHouseNumber() + ", " + address.getPostalCode() + " "
                + address.getCity() + ", " + address.getCountry();

        List<CustomerOrderDetailDto.Item> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(id)
                .stream()
                .map(item -> new CustomerOrderDetailDto.Item(item.getPizzaName(), item.getPizzaIngredients(),
                        item.getPizzaSizeName(), item.getPizzaPrice(), item.getQuantity(), item.getSubtotal()))
                .toList();
        List<OrderStatusHistory> events = order.getStatusHistory();
        // Acknowledge only the event actually shown, not a later concurrent change.
        Long seenEventId = events.stream().max(java.util.Comparator.comparing(OrderStatusHistory::getId))
                .filter(event -> event.getOrderStatus() == order.getStatus())
                .filter(event -> event.getCustomerSeenAt() == null)
                .map(OrderStatusHistory::getId).orElse(null);
        List<CustomerOrderDetailDto.HistoryEntry> history = events.stream()
                .map(entry -> new CustomerOrderDetailDto.HistoryEntry(entry.getOrderStatus(), entry.getChangedAt()))
                .toList();
        CustomerOrderSummaryDto summary = new CustomerOrderSummaryDto(order.getId(), order.getOrderNumber(),
                order.getCreatedAt(), order.getStatus(), order.getTotalPrice());
        PaymentMethod payment = order.getPaymentMethod();
        return new CustomerOrderDetailDto(summary, order.getRecipientName(), order.getPhone(), addressText,
                address == null ? null : address.getApartment(), address == null ? null : address.getDeliveryNote(),
                payment.label(), payment.stateLabel(order.isPaid(), order.getStatus()),
                order.isPaid(), items, history, seenEventId);
    }

    @Transactional
    public void markSeen(Long id, Long eventId) {
        Long customerId = currentUserService.getCurrentUser("CUSTOMER").getId();
        // Both ownership and the exact displayed event are checked in the update.
        historyRepository.markCustomerSeen(id, eventId, customerId, LocalDateTime.now());
    }

    @Transactional
    public boolean cancel(Long id) {
        User customer = currentUserService.getCurrentUser("CUSTOMER");
        Order order = orderRepository.findOwnOrderForUpdate(id, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Objednávka sa nenašla."));
        if (order.getStatus() != OrderStatus.NEW) {
            return false;
        }
        // Preserve paidAt as evidence of the original simulated payment.
        // CANCELLED + paid card represents a full simulated refund, not a real transfer.
        order.setStatus(OrderStatus.CANCELLED);
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setChangedBy(customer);
        history.setOrderStatus(OrderStatus.CANCELLED);
        historyRepository.save(history);
        return true;
    }

}