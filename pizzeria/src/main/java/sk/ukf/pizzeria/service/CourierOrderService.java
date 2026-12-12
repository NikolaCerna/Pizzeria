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
import sk.ukf.pizzeria.dto.CourierOrderDetailDto;
import sk.ukf.pizzeria.dto.CourierOrderSummaryDto;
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
import sk.ukf.pizzeria.repository.UserRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Service
@PreAuthorize("hasRole('COURIER')")
public class CourierOrderService {
    private static final int PAGE_SIZE = 6;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final UserRepository userRepository;

    public CourierOrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
                               OrderStatusHistoryRepository historyRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<CourierOrderSummaryDto> getOrders(OrderStatus status, String search, String sort, int page) {
        User courier = currentCourier();
        if (status != OrderStatus.READY && status != OrderStatus.OUT_FOR_DELIVERY
                && status != OrderStatus.DELIVERED) {
            throw new IllegalArgumentException("Nepovolený stav rozvozu.");
        }
        boolean newest = "newest".equals(sort)
                || ("priority".equals(sort) && status == OrderStatus.DELIVERED);
        Sort ordering = Sort.by(newest ? Sort.Direction.DESC : Sort.Direction.ASC, "createdAt", "id");
        Long courierId = status == OrderStatus.READY ? null : courier.getId();
        return orderRepository.findCourierOrders(status, courierId, search,
                PageRequest.of(page, PAGE_SIZE, ordering));
    }

    @Transactional(readOnly = true)
    public CourierOrderDetailDto getDetail(Long id) {
        Order order = orderRepository.findByIdAndCourierIdAndDeletedAtIsNull(id, currentCourier().getId())
                .filter(o -> o.getStatus() == OrderStatus.OUT_FOR_DELIVERY || o.getStatus() == OrderStatus.DELIVERED)
                .orElseThrow(() -> new ResourceNotFoundException("Rozvoz sa nenašiel."));
        OrderAddress address = order.getAddress();
        String addressText = address == null ? "Adresa nie je evidovaná" : address.getStreet() + " "
                + address.getHouseNumber() + ", " + address.getPostalCode() + " "
                + address.getCity() + ", " + address.getCountry();
        String mapUrl = address == null ? null : "https://www.google.com/maps/dir/?api=1&destination="
                + URLEncoder.encode(addressText, StandardCharsets.UTF_8);
        String phoneLink = order.getPhone().replaceAll("[^0-9+]", "");
        if (!phoneLink.matches("\\+?[0-9]+")) {
            phoneLink = null;
        }
        List<CourierOrderDetailDto.Item> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(id)
                .stream().map(item -> new CourierOrderDetailDto.Item(item.getPizzaName(),
                        item.getPizzaSizeName(), item.getQuantity(), item.getSubtotal())).toList();
        CourierOrderSummaryDto summary = new CourierOrderSummaryDto(order.getId(), order.getOrderNumber(),
                order.getCreatedAt(), order.getStatus(), order.getTotalPrice(),
                address == null ? null : address.getCity(),
                address == null ? null : address.getStreet(),
                address == null ? null : address.getHouseNumber(), order.getPaymentMethod(), order.getPaidAt());
        return new CourierOrderDetailDto(summary, order.getRecipientName(), order.getPhone(), phoneLink,
                addressText, address == null ? null : address.getApartment(),
                address == null ? null : address.getDeliveryNote(), mapUrl, items);
    }

    @Transactional
    public boolean claim(Long id) {
        User courier = currentCourier();
        Order order = orderRepository.findOrderForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rozvoz sa nenašiel."));
        if (order.getStatus() != OrderStatus.READY || order.getCourier() != null
                || order.getAddress() == null
                || (order.getPaymentMethod() == PaymentMethod.CARD && !order.isPaid())) {
            return false;
        }
        order.setCourier(courier);
        changeStatus(order, courier, OrderStatus.OUT_FOR_DELIVERY);
        return true;
    }

    @Transactional
    public boolean deliver(Long id) {
        User courier = currentCourier();
        Order order = orderRepository.findOrderForUpdate(id)
                .filter(o -> o.getCourier() != null && courier.getId().equals(o.getCourier().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Rozvoz sa nenašiel."));
        if (order.getStatus() != OrderStatus.OUT_FOR_DELIVERY
                || (order.getPaymentMethod() == PaymentMethod.CARD && !order.isPaid())) {
            return false;
        }
        // Confirming a cash delivery also confirms receipt of cash; online payments stay unchanged.
        if (order.getPaymentMethod() == PaymentMethod.CASH && !order.isPaid()) {
            order.setPaidAt(LocalDateTime.now());
        }
        changeStatus(order, courier, OrderStatus.DELIVERED);
        return true;
    }

    private void changeStatus(Order order, User courier, OrderStatus status) {
        order.setStatus(status);
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setChangedBy(courier);
        history.setOrderStatus(status);
        historyRepository.save(history);
    }

    private User currentCourier() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Prístup je povolený iba kuriérovi.");
        }
        return userRepository.findById(principal.getId())
                .filter(user -> user.isActive() && user.getDeletedAt() == null
                        && "COURIER".equals(user.getRole().getName()))
                .orElseThrow(() -> new AccessDeniedException("Kuriérsky účet nie je dostupný."));
    }
}