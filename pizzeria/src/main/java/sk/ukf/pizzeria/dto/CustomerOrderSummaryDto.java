package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record CustomerOrderSummaryDto(
        Long id,
        String orderNumber,
        LocalDateTime createdAt,
        OrderStatus status,
        BigDecimal totalPrice
) {
    public String createdAtLabel() {
        return formatDate(createdAt);
    }

    public static String formatDate(LocalDateTime date) {
        return date == null ? "" : date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }
}