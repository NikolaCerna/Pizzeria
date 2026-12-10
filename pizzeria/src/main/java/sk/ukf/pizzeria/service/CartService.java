package sk.ukf.pizzeria.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.CartDto;
import sk.ukf.pizzeria.dto.CartItemDto;
import sk.ukf.pizzeria.dto.CartItemForm;
import sk.ukf.pizzeria.entity.CartItem;
import sk.ukf.pizzeria.entity.Pizza;
import sk.ukf.pizzeria.entity.PizzaVariant;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.exception.CartException;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.CartItemRepository;
import sk.ukf.pizzeria.repository.PizzaRepository;
import sk.ukf.pizzeria.repository.PizzaVariantRepository;
import sk.ukf.pizzeria.repository.UserRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

import java.math.BigDecimal;
import java.util.List;

@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class CartService {

    private static final int MAX_QUANTITY = 99;
    private static final String PLACEHOLDER_IMAGE = "/images/pizza-placeholder.svg";

    private final CartItemRepository cartItemRepository;
    private final PizzaVariantRepository pizzaVariantRepository;
    private final PizzaRepository pizzaRepository;
    private final UserRepository userRepository;

    public CartService(CartItemRepository cartItemRepository,
                       PizzaVariantRepository pizzaVariantRepository,
                       PizzaRepository pizzaRepository,
                       UserRepository userRepository) {
        this.cartItemRepository = cartItemRepository;
        this.pizzaVariantRepository = pizzaVariantRepository;
        this.pizzaRepository = pizzaRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public long getCartQuantity() {
        return cartItemRepository.sumQuantityByUserId(currentPrincipal().getId());
    }

    @Transactional(readOnly = true)
    public CartDto getCart() {
        User user = currentCustomer(false);
        List<CartItem> items = cartItemRepository.findAllByUserIdOrderByIdAsc(user.getId());

        // The cart query fetches variants, pizzas and sizes; ingredients are loaded in bulk.
        List<Long> pizzaIds = items.stream()
                .map(item -> item.getPizzaVariant().getPizza().getId())
                .distinct()
                .toList();
        if (!pizzaIds.isEmpty()) {
            pizzaRepository.findWithIngredientsByIds(pizzaIds);
        }

        List<CartItemDto> views = items.stream().map(this::mapToDto).toList();
        BigDecimal total = views.stream()
                .map(CartItemDto::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long quantity = views.stream().mapToLong(CartItemDto::quantity).sum();
        boolean hasUnavailableItems = views.stream().anyMatch(item -> !item.available());

        return new CartDto(views, total, quantity, hasUnavailableItems);
    }

    @Transactional(readOnly = true)
    public void checkOwnership(Long itemId) {
        ownItem(itemId, currentCustomer(false));
    }

    @Transactional
    public void add(String slug, CartItemForm form) {
        validateQuantity(form.getQuantity());
        User user = currentCustomer(true);
        PizzaVariant variant = pizzaVariantRepository.findByIdAndActiveTrue(form.getVariantId())
                .orElseThrow(() -> new CartException("variantId", "Vybraná veľkosť už nie je dostupná."));
        if (!variant.getPizza().getSlug().equals(slug) || !isOrderable(variant)) {
            throw new CartException("variantId", "Vybraná pizza alebo veľkosť už nie je dostupná.");
        }

        CartItem item = cartItemRepository.findByUserIdAndPizzaVariantId(user.getId(), variant.getId())
                .orElse(null);
        if (item == null) {
            item = new CartItem();
            item.setUser(user);
            item.setPizzaVariant(variant);
            item.setQuantity(form.getQuantity());
        } else {
            long combined = (long) item.getQuantity() + form.getQuantity();
            if (combined > MAX_QUANTITY) {
                throw new CartException("quantity", "V košíku môžete mať najviac 99 kusov jednej veľkosti pizze.");
            }
            item.setQuantity((int) combined);
        }
        cartItemRepository.save(item);
    }

    @Transactional
    public void updateQuantity(Long itemId, Integer quantity) {
        User user = currentCustomer(true);
        CartItem item = ownItem(itemId, user);
        validateQuantity(quantity);
        if (!isOrderable(item.getPizzaVariant())) {
            throw new CartException("quantity", "Táto položka už nie je dostupná. Odstráňte ju z košíka.");
        }
        item.setQuantity(quantity);
    }

    @Transactional
    public void remove(Long itemId) {
        User user = currentCustomer(true);
        cartItemRepository.delete(ownItem(itemId, user));
    }

    private CartItem ownItem(Long itemId, User user) {
        return cartItemRepository.findByIdAndUserId(itemId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Položka košíka sa nenašla."));
    }

    private UserPrincipal currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Prístup je povolený iba zákazníkovi.");
        }

        return principal;
    }

    private User currentCustomer(boolean forUpdate) {
        UserPrincipal principal = currentPrincipal();
        // Reuse the MariaDB-compatible user lock from address management.
        // Serializes cart writes for a customer, including duplicate adds.
        return (forUpdate ? userRepository.findByIdForUpdate(principal.getId())
                : userRepository.findById(principal.getId()))
                .filter(user -> user.isActive() && user.getDeletedAt() == null
                        && "CUSTOMER".equals(user.getRole().getName()))
                .orElseThrow(() -> new AccessDeniedException("Zákaznícky účet nie je dostupný."));
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity < 1 || quantity > MAX_QUANTITY) {
            throw new CartException("quantity", "Zadajte množstvo od 1 do 99.");
        }
    }

    private boolean isOrderable(PizzaVariant variant) {
        Pizza pizza = variant.getPizza();
        return pizza.isAvailable() && pizza.getDeletedAt() == null
                && variant.isActive()
                && variant.getPizzaSize().isActive()
                && variant.getPizzaSize().getDeletedAt() == null
                && pizza.getIngredients().stream().allMatch(ingredient ->
                ingredient.isActive() && ingredient.getDeletedAt() == null);
    }

    private CartItemDto mapToDto(CartItem item) {
        PizzaVariant variant = item.getPizzaVariant();
        Pizza pizza = variant.getPizza();
        String imagePath = pizza.getImagePath();
        if (imagePath == null || imagePath.isBlank()) {
            imagePath = PLACEHOLDER_IMAGE;
        }
        BigDecimal lineTotal = variant.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));

        return new CartItemDto(item.getId(), pizza.getName(), pizza.getSlug(), imagePath,
                variant.getPizzaSize().getName(), variant.getPizzaSize().getCentimetres(),
                variant.getWeightGrams(), item.getQuantity(), variant.getPrice(), lineTotal,
                isOrderable(variant), pizza.isAvailable() && pizza.getDeletedAt() == null);
    }
}