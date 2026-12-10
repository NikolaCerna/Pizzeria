package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class CartQuantityForm {

    @NotNull(message = "Zadajte množstvo.")
    @Min(value = 1, message = "Množstvo musí byť aspoň 1.")
    @Max(value = 99, message = "Množstvo môže byť najviac 99.")
    private Integer quantity;

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}