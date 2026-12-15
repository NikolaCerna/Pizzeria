package sk.ukf.pizzeria.service;

import org.springframework.security.access.prepost.PreAuthorize;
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
    private final CurrentUserService currentUserService;

    public CartService(CartItemRepository cartItemRepository,
                       PizzaVariantRepository pizzaVariantRepository,
                       PizzaRepository pizzaRepository,
                       CurrentUserService currentUserService) {
        this.cartItemRepository = cartItemRepository;
        this.pizzaVariantRepository = pizzaVariantRepository;
        this.pizzaRepository = pizzaRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public long getCartQuantity() {
        return cartItemRepository.sumQuantityByUserId(currentUserService.getCurrentUserId());
    }

    @Transactional(readOnly = true)
    public CartDto getCart() {
        User user = currentUserService.getCurrentUser("CUSTOMER");
        List<CartItem> items = cartItemRepository.findAllByUserIdOrderByIdAsc(user.getId());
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
        ownItem(itemId, currentUserService.getCurrentUser("CUSTOMER"));
    }

    @Transactional
    public void add(String slug, CartItemForm form) {
        validateQuantity(form.getQuantity());
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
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
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
        CartItem item = ownItem(itemId, user);
        validateQuantity(quantity);
        if (!isOrderable(item.getPizzaVariant())) {
            throw new CartException("quantity", "Táto položka už nie je dostupná. Odstráňte ju z košíka.");
        }
        item.setQuantity(quantity);
    }

    @Transactional
    public void remove(Long itemId) {
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
        cartItemRepository.delete(ownItem(itemId, user));
    }

    @Transactional
    public void clear() {
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
        cartItemRepository.deleteAllByUserId(user.getId());
    }

    private CartItem ownItem(Long itemId, User user) {
        return cartItemRepository.findByIdAndUserId(itemId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Položka košíka sa nenašla."));
    }




    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity < 1 || quantity > MAX_QUANTITY) {
            throw new CartException("quantity", "Zadajte množstvo od 1 do 99.");
        }
    }

    static boolean isOrderable(PizzaVariant variant) {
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