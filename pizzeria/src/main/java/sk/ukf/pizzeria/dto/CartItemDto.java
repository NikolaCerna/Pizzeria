package sk.ukf.pizzeria.dto;

import java.math.BigDecimal;

public record CartItemDto(
        Long id,
        String pizzaName,
        String pizzaSlug,
        String imagePath,
        String sizeName,
        int centimetres,
        int weightGrams,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        boolean available,
        boolean detailAvailable
) {
}