package sk.ukf.pizzeria.dto;

import java.math.BigDecimal;

public record PizzaVariantDto(
        Long id,
        String sizeName,
        int centimetres,
        int weightGrams,
        BigDecimal price
) {
}