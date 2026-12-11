package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class PizzaVariantFormDto {

    @NotNull
    private Long sizeId;

    private boolean active;

    @DecimalMin(value = "0.01",
            message = "Cena musí byť väčšia ako 0 €.")
    @Digits(integer = 8, fraction = 2,
            message = "Cena môže mať najviac dve desatinné miesta.")
    private BigDecimal price;

    @Min(value = 1,
            message = "Hmotnosť musí byť väčšia ako 0 g.")
    @Max(value = 10000,
            message = "Hmotnosť môže byť najviac 10 000 g.")
    private Integer weightGrams;

    public Long getSizeId() {
        return sizeId;
    }

    public void setSizeId(Long sizeId) {
        this.sizeId = sizeId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getWeightGrams() {
        return weightGrams;
    }

    public void setWeightGrams(Integer weightGrams) {
        this.weightGrams = weightGrams;
    }
}