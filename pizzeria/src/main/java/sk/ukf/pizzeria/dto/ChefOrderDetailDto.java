package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.enums.OrderStatus;

import java.util.List;

public record ChefOrderDetailDto(
        CustomerOrderSummaryDto summary,
        boolean canAccept,
        boolean canFinish,
        List<Item> items,
        List<HistoryEntry> history
) {

    public record Item(
            String pizzaName,
            String pizzaSizeName,
            String pizzaIngredients,
            int quantity
    ) {
    }

    public record HistoryEntry(
            OrderStatus status,
            String changedAt,
            String changedBy
    ) {
    }
}