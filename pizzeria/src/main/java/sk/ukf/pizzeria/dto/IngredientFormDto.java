package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class IngredientFormDto {

    @NotBlank(message = "Zadajte názov ingrediencie.")
    @Size(max = 45,
            message = "Názov môže mať najviac 45 znakov.")
    private String name;

    @NotNull(message = "Zadajte cenu ingrediencie.")
    @DecimalMin(value = "0.00",
            message = "Cena nesmie byť záporná.")
    @Digits(integer = 8, fraction = 2,
            message = "Zadajte platnú cenu s najviac dvoma desatinnými miestami.")
    private BigDecimal price = BigDecimal.ZERO;

    private boolean base;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public boolean isBase() {
        return base;
    }

    public void setBase(boolean base) {
        this.base = base;
    }
}