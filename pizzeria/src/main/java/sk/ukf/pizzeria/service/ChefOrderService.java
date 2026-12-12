package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.ChefOrderDetailDto;
import sk.ukf.pizzeria.dto.CustomerOrderSummaryDto;
import sk.ukf.pizzeria.entity.Order;
import sk.ukf.pizzeria.entity.OrderStatusHistory;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.OrderRepository;
import sk.ukf.pizzeria.repository.OrderItemRepository;
import sk.ukf.pizzeria.repository.OrderStatusHistoryRepository;
import sk.ukf.pizzeria.repository.UserRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

import java.util.List;

@Service
@PreAuthorize("hasRole('CHEF')")
@Transactional(readOnly = true)
public class ChefOrderService {

    private static final int PAGE_SIZE = 6;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final UserRepository userRepository;

    public ChefOrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderStatusHistoryRepository historyRepository,
            UserRepository userRepository
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    public Page<CustomerOrderSummaryDto> getOrders(
            String tab,
            String search,
            String sort,
            int page
    ) {

        User chef = currentChef();

        String normalizedSearch =
                search == null ? "" : search.trim();

        Sort sorting = switch (sort) {
            case "oldest" ->
                    Sort.by(Sort.Direction.ASC, "createdAt", "id");

            case "price-asc" ->
                    Sort.by(Sort.Direction.ASC, "totalPrice", "id");

            case "price-desc" ->
                    Sort.by(Sort.Direction.DESC, "totalPrice", "id");

            default ->
                    Sort.by(Sort.Direction.DESC, "createdAt", "id");
        };

        PageRequest request = PageRequest.of(
                Math.max(0, page),
                PAGE_SIZE,
                sorting
        );

        Page<Order> orders = switch (tab) {

            case "preparation" ->
                    orderRepository
                            .findAllByCookIdAndStatusInAndDeletedAtIsNullAndOrderNumberContainingIgnoreCase(
                                    chef.getId(),
                                    List.of(OrderStatus.IN_PREPARATION),
                                    normalizedSearch,
                                    request
                            );

            case "history" ->
                    orderRepository
                            .findAllByCookIdAndStatusInAndDeletedAtIsNullAndOrderNumberContainingIgnoreCase(
                                    chef.getId(),
                                    List.of(
                                            OrderStatus.READY,
                                            OrderStatus.OUT_FOR_DELIVERY,
                                            OrderStatus.DELIVERED
                                    ),
                                    normalizedSearch,
                                    request
                            );

            default ->
                    orderRepository
                            .findAllByStatusAndCookIsNullAndDeletedAtIsNullAndOrderNumberContainingIgnoreCase(
                                    OrderStatus.NEW,
                                    normalizedSearch,
                                    request
                            );
        };

        return orders.map(this::mapSummary);
    }

    private CustomerOrderSummaryDto mapSummary(Order order) {

        return new CustomerOrderSummaryDto(
                order.getId(),
                order.getOrderNumber(),
                order.getCreatedAt(),
                order.getStatus(),
                order.getTotalPrice()
        );
    }

    public ChefOrderDetailDto getDetail(Long id) {

        User chef = currentChef();

        Order order = orderRepository.findById(id)
                .filter(o -> o.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Objednávka sa nenašla."
                ));

        boolean canAccept =
                order.getStatus() == OrderStatus.NEW
                        && order.getCook() == null;

        boolean ownOrder = belongsToChef(order, chef);

        if (!canAccept && !ownOrder) {
            throw new ResourceNotFoundException(
                    "Objednávka sa nenašla."
            );
        }

        boolean canFinish =
                ownOrder
                        && order.getStatus() == OrderStatus.IN_PREPARATION;

        List<ChefOrderDetailDto.Item> items =
                orderItemRepository
                        .findAllByOrderIdOrderByIdAsc(id)
                        .stream()
                        .map(item -> new ChefOrderDetailDto.Item(
                                item.getPizzaName(),
                                item.getPizzaSizeName(),
                                item.getPizzaIngredients(),
                                item.getQuantity()
                        ))
                        .toList();

        List<ChefOrderDetailDto.HistoryEntry> history =
                historyRepository
                        .findAllByOrderIdOrderByChangedAtAscIdAsc(id)
                        .stream()
                        .map(entry -> new ChefOrderDetailDto.HistoryEntry(
                                entry.getOrderStatus(),
                                CustomerOrderSummaryDto.formatDate(
                                        entry.getChangedAt()
                                ),
                                getUserName(entry.getChangedBy())
                        ))
                        .toList();

        return new ChefOrderDetailDto(
                mapSummary(order),
                canAccept,
                canFinish,
                items,
                history
        );
    }

    @Transactional
    public void accept(Long id) {

        User chef = currentChef();

        Order order = findForUpdate(id);

        if (order.getStatus() != OrderStatus.NEW
                || order.getCook() != null) {

            throw new IllegalArgumentException(
                    "Objednávka už bola prevzatá alebo zrušená."
            );
        }

        order.setCook(chef);
        order.setStatus(OrderStatus.IN_PREPARATION);

        saveHistory(
                order,
                chef,
                OrderStatus.IN_PREPARATION
        );
    }

    @Transactional
    public void finish(Long id) {

        User chef = currentChef();

        Order order = findForUpdate(id);

        if (!belongsToChef(order, chef)) {
            throw new ResourceNotFoundException(
                    "Objednávka sa nenašla."
            );
        }

        if (order.getStatus() != OrderStatus.IN_PREPARATION) {
            throw new IllegalArgumentException(
                    "Objednávka nie je v príprave."
            );
        }

        order.setStatus(OrderStatus.READY);

        saveHistory(
                order,
                chef,
                OrderStatus.READY
        );
    }

    private Order findForUpdate(Long id) {

        return orderRepository.findChefOrderForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Objednávka sa nenašla."
                ));
    }

    private boolean belongsToChef(Order order, User chef) {

        return order.getCook() != null
                && chef.getId().equals(order.getCook().getId());
    }

    private void saveHistory(
            Order order,
            User chef,
            OrderStatus status
    ) {

        OrderStatusHistory history = new OrderStatusHistory();

        history.setOrder(order);
        history.setChangedBy(chef);
        history.setOrderStatus(status);

        historyRepository.save(history);
    }

    private String getUserName(User user) {

        if (user == null) {
            return "Systém";
        }

        if (user.getProfile() == null) {
            return user.getEmail();
        }

        return user.getProfile().getFirstName()
                + " "
                + user.getProfile().getLastName();
    }

    private User currentChef() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof UserPrincipal principal)) {

            throw new AccessDeniedException(
                    "Prístup je povolený iba kuchárovi."
            );
        }

        return userRepository.findById(principal.getId())
                .filter(user ->
                        user.isActive()
                                && user.getDeletedAt() == null
                                && "CHEF".equals(user.getRole().getName())
                )
                .orElseThrow(() -> new AccessDeniedException(
                        "Kuchársky účet nie je dostupný."
                ));
    }
}