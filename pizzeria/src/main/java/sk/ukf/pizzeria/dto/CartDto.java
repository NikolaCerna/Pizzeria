package sk.ukf.pizzeria.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartDto(
        List<CartItemDto> items,
        BigDecimal total,
        long quantity,
        boolean hasUnavailableItems
) {
}