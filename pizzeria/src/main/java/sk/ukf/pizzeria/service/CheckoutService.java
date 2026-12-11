package sk.ukf.pizzeria.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.CheckoutForm;
import sk.ukf.pizzeria.dto.OrderConfirmationDto;
import sk.ukf.pizzeria.entity.Address;
import sk.ukf.pizzeria.entity.CartItem;
import sk.ukf.pizzeria.entity.Ingredient;
import sk.ukf.pizzeria.entity.Order;
import sk.ukf.pizzeria.entity.OrderAddress;
import sk.ukf.pizzeria.entity.OrderItem;
import sk.ukf.pizzeria.entity.OrderStatusHistory;
import sk.ukf.pizzeria.entity.Pizza;
import sk.ukf.pizzeria.entity.PizzaVariant;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.enums.PaymentMethod;
import sk.ukf.pizzeria.exception.CheckoutException;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.AddressRepository;
import sk.ukf.pizzeria.repository.CartItemRepository;
import sk.ukf.pizzeria.repository.OrderRepository;
import sk.ukf.pizzeria.repository.PizzaRepository;
import sk.ukf.pizzeria.repository.UserRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class CheckoutService {

    private static final BigDecimal MAX_TOTAL = new BigDecimal("99999999.99");

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final CartItemRepository cartItemRepository;
    private final PizzaRepository pizzaRepository;
    private final OrderRepository orderRepository;

    public CheckoutService(UserRepository userRepository,
                           AddressRepository addressRepository,
                           CartItemRepository cartItemRepository,
                           PizzaRepository pizzaRepository,
                           OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.cartItemRepository = cartItemRepository;
        this.pizzaRepository = pizzaRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public CheckoutForm newForm() {
        User customer = currentCustomer(false);
        CheckoutForm form = new CheckoutForm();
        if (customer.getProfile() != null) {
            form.setRecipientName(customer.getProfile().getFirstName() + " "
                    + customer.getProfile().getLastName());
            form.setPhone(customer.getProfile().getPhone());
        }
        List<Address> addresses = addressRepository.findAllByUserIdAndDeletedAtIsNull(customer.getId());
        addresses.stream().filter(Address::isDefaultAddress).findFirst()
                .or(() -> addresses.stream().min(Comparator.comparing(Address::getId)))
                .ifPresent(address -> form.setAddressId(address.getId()));
        return form;
    }

    @Transactional
    public Long placeOrder(CheckoutForm form) {
        // The same customer-row lock as in cart and address management.
        // Concurrent checkouts for one customer cannot consume the same cart twice.
        User customer = currentCustomer(true);
        Address address = addressRepository.findByIdAndUserIdAndDeletedAtIsNull(
                        form.getAddressId(), customer.getId())
                .orElseThrow(() -> new CheckoutException("addressId", "Vyberte platnú vlastnú adresu."));
        List<CartItem> cartItems = cartItemRepository.findAllByUserIdOrderByIdAsc(customer.getId());
        if (cartItems.isEmpty()) {
            throw new CheckoutException(null, "Váš košík je prázdny.");
        }

        List<Long> pizzaIds = cartItems.stream()
                .map(item -> item.getPizzaVariant().getPizza().getId())
                .distinct()
                .toList();
        pizzaRepository.findWithIngredientsByIds(pizzaIds);

        Order order = new Order();
        order.setCustomer(customer);
        order.setOrderNumber("PZ-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT));
        order.setRecipientName(form.getRecipientName());
        order.setPhone(form.getPhone());
        order.setPaymentMethod(form.getPaymentMethod());
        order.setStatus(OrderStatus.NEW);
        order.setAddress(copyAddress(address));

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            PizzaVariant variant = cartItem.getPizzaVariant();
            if (!CartService.isOrderable(variant)) {
                throw new CheckoutException(null, "Košík obsahuje nedostupnú pizzu alebo veľkosť. Upravte košík.");
            }
            if (cartItem.getQuantity() < 1 || cartItem.getQuantity() > 99
                    || variant.getPrice() == null || variant.getPrice().signum() < 0) {
                throw new CheckoutException(null, "Košík obsahuje neplatnú položku. Upravte košík.");
            }
            OrderItem item = copyItem(cartItem);
            total = total.add(item.getSubtotal());
            order.addItem(item);
        }
        if (total.compareTo(MAX_TOTAL) > 0) {
            throw new CheckoutException(null, "Celková cena je príliš vysoká. Upravte množstvo v košíku.");
        }
        if (form.getQuotedTotal() == null || total.compareTo(form.getQuotedTotal()) != 0) {
            throw new CheckoutException(null, "Celková cena košíka sa zmenila. Skontrolujte aktuálny súhrn a potvrďte objednávku znova.");
        }
        order.setTotalPrice(total);
        // School project: online card payment is simulated, no money is transferred.
        if (order.getPaymentMethod() == PaymentMethod.CARD) {
            order.setPaidAt(LocalDateTime.now());
        }

        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrderStatus(OrderStatus.NEW);
        history.setChangedBy(customer);
        order.addStatusHistory(history);

        // The existing CascadeType.PERSIST mappings save the address, items and initial status.
        // If any write fails, the transaction rolls back, including deletion of the cart.
        Order saved = orderRepository.saveAndFlush(order);
        cartItemRepository.deleteAll(cartItems);
        return saved.getId();
    }

    @Transactional(readOnly = true)
    public OrderConfirmationDto getConfirmation(Long id) {
        User customer = currentCustomer(false);
        Order order = orderRepository.findByIdAndCustomerIdAndDeletedAtIsNull(id, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Objednávka sa nenašla."));
        OrderAddress address = order.getAddress();
        String addressText = address.getStreet() + " " + address.getHouseNumber() + ", "
                + address.getPostalCode() + " " + address.getCity() + ", " + address.getCountry();
        PaymentMethod payment = order.getPaymentMethod();
        return new OrderConfirmationDto(order.getOrderNumber(), order.getRecipientName(), order.getPhone(),
                addressText, address.getApartment(), address.getDeliveryNote(), payment.label(),
                payment.stateLabel(order.isPaid(), order.getStatus()), order.getTotalPrice());
    }

    private User currentCustomer(boolean forUpdate) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Prístup je povolený iba zákazníkovi.");
        }
        return (forUpdate ? userRepository.findByIdForUpdate(principal.getId())
                : userRepository.findById(principal.getId()))
                .filter(user -> user.isActive() && user.getDeletedAt() == null
                        && "CUSTOMER".equals(user.getRole().getName()))
                .orElseThrow(() -> new AccessDeniedException("Zákaznícky účet nie je dostupný."));
    }

    private OrderItem copyItem(CartItem cartItem) {
        PizzaVariant variant = cartItem.getPizzaVariant();
        Pizza pizza = variant.getPizza();
        OrderItem item = new OrderItem();
        item.setPizzaVariant(variant);
        item.setPizzaName(pizza.getName());
        item.setPizzaIngredients(pizza.getIngredients().stream()
                .map(Ingredient::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.joining(", ")));
        item.setPizzaSizeName(variant.getPizzaSize().getName());
        item.setPizzaPrice(variant.getPrice());
        item.setQuantity(cartItem.getQuantity());
        return item;
    }

    private OrderAddress copyAddress(Address address) {
        OrderAddress snapshot = new OrderAddress();
        snapshot.setStreet(address.getStreet());
        snapshot.setHouseNumber(address.getHouseNumber());
        snapshot.setCity(address.getCity());
        snapshot.setPostalCode(address.getPostalCode());
        snapshot.setCountry(address.getCountry());
        snapshot.setApartment(address.getApartment());
        snapshot.setDeliveryNote(address.getDeliveryNote());
        snapshot.setLatitude(address.getLatitude());
        snapshot.setLongitude(address.getLongitude());
        snapshot.setExternalAddressId(address.getExternalAddressId());
        return snapshot;
    }
}