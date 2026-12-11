package sk.ukf.pizzeria.dto;

import java.math.BigDecimal;
import java.util.List;

public record ManagedPizzaDto(
        Long id,
        String name,
        String slug,
        String imagePath,
        boolean available,
        boolean archived,
        boolean orderable,
        int availableVariantCount,
        BigDecimal minPrice,
        List<String> ingredients,
        List<String> unavailableIngredients,
        List<String> tags
) {
}