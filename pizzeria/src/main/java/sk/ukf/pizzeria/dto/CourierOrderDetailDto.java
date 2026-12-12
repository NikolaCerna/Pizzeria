package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.enums.PaymentMethod;

import java.math.BigDecimal;
import java.util.List;

public record CourierOrderDetailDto(CourierOrderSummaryDto summary, String recipientName,
                                    String phone, String phoneLink, String address,
                                    String apartment, String deliveryNote, String mapUrl,
                                    List<Item> items) {
    public boolean preview() {
        return summary.status() == OrderStatus.READY;
    }

    public boolean active() {
        return summary.status() == OrderStatus.OUT_FOR_DELIVERY;
    }

    public boolean cashDue() {
        return (preview() || active()) && summary.paymentMethod() == PaymentMethod.CASH && summary.paidAt() == null;
    }

    public boolean unpaidCard() {
        return summary.paymentMethod() == PaymentMethod.CARD && summary.paidAt() == null;
    }

    public record Item(String pizzaName, String sizeName, int quantity, BigDecimal subtotal) {
    }
}