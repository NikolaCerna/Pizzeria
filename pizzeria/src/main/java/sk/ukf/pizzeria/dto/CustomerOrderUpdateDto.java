package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.enums.OrderStatus;

public record CustomerOrderUpdateDto(Long orderId, Long historyId, OrderStatus status) {
    public String message() {
        return switch (status) {
            case NEW -> "Objednávka bola vytvorená.";
            case IN_PREPARATION -> "Kuchár prevzal objednávku.";
            case READY -> "Objednávka je pripravená na rozvoz.";
            case OUT_FOR_DELIVERY -> "Kuriér prevzal objednávku.";
            case DELIVERED -> "Objednávka bola doručená.";
            case CANCELLED -> "Objednávka bola zrušená.";
        };
    }
}