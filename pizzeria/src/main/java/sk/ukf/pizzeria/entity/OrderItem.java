package sk.ukf.pizzeria.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "order_item")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pizza_name", nullable = false, length = 45)
    private String pizzaName;

    @Column(name = "pizza_ingredients", nullable = false, columnDefinition = "TEXT")
    private String pizzaIngredients;

    @Column(name = "pizza_size_name", nullable = false, length = 45)
    private String pizzaSizeName;

    @Column(name = "pizza_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal pizzaPrice;

    @Column(nullable = false)
    private int quantity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pizza_variant_id", nullable = false)
    private PizzaVariant pizzaVariant;

    public BigDecimal getSubtotal() {
        return pizzaPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() {
        return id;
    }

    public String getPizzaName() {
        return pizzaName;
    }

    public void setPizzaName(String pizzaName) {
        this.pizzaName = pizzaName;
    }

    public String getPizzaIngredients() {
        return pizzaIngredients;
    }

    public void setPizzaIngredients(String pizzaIngredients) {
        this.pizzaIngredients = pizzaIngredients;
    }

    public String getPizzaSizeName() {
        return pizzaSizeName;
    }

    public void setPizzaSizeName(String pizzaSizeName) {
        this.pizzaSizeName = pizzaSizeName;
    }

    public BigDecimal getPizzaPrice() {
        return pizzaPrice;
    }

    public void setPizzaPrice(BigDecimal pizzaPrice) {
        this.pizzaPrice = pizzaPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public PizzaVariant getPizzaVariant() {
        return pizzaVariant;
    }

    public void setPizzaVariant(PizzaVariant pizzaVariant) {
        this.pizzaVariant = pizzaVariant;
    }
}