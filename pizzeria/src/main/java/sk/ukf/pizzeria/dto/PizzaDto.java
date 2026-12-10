package sk.ukf.pizzeria.dto;

import java.math.BigDecimal;
import java.util.List;

public record PizzaDto(
        Long id,
        String name,
        String slug,
        String imagePath,
        BigDecimal minPrice,
        List<String> ingredients,
        List<String> tags,
        List<PizzaVariantDto> variants,
        boolean hasUnavailableIngredients
) {
}