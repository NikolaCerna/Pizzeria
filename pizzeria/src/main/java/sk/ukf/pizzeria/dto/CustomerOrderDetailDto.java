package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CustomerOrderDetailDto(
        CustomerOrderSummaryDto summary,
        String recipientName,
        String phone,
        String address,
        String apartment,
        String deliveryNote,
        String paymentLabel,
        String paymentStateLabel,
        boolean paid,
        List<Item> items,
        List<HistoryEntry> history,
        Long seenEventId
) {
    public boolean cancellable() {
        return summary.status() == OrderStatus.NEW;
    }

    public record Item(String pizzaName, String ingredients, String sizeName,
                       BigDecimal unitPrice, int quantity, BigDecimal subtotal) {
    }

    public record HistoryEntry(OrderStatus status, LocalDateTime changedAt) {
        public String changedAtLabel() {
            return CustomerOrderSummaryDto.formatDate(changedAt);
        }
    }
}