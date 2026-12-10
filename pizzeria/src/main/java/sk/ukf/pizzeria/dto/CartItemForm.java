package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CartItemForm extends CartQuantityForm {

    @NotNull(message = "Vyberte veľkosť pizze.")
    @Positive(message = "Vyberte platnú veľkosť pizze.")
    private Long variantId;

    public Long getVariantId() {
        return variantId;
    }

    public void setVariantId(Long variantId) {
        this.variantId = variantId;
    }
}