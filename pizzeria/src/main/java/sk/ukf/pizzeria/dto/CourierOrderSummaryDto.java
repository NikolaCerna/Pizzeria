package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CourierOrderSummaryDto(Long id, String orderNumber, LocalDateTime createdAt,
                                     OrderStatus status, BigDecimal totalPrice, String city, String street, String houseNumber,
                                     PaymentMethod paymentMethod, LocalDateTime paidAt) {
    public boolean claimable() {
        return status == OrderStatus.READY && city != null
                && (paymentMethod != PaymentMethod.CARD || paidAt != null);
    }

    public String addressLabel() {
        if (city == null) return "Adresa nie je evidovaná";
        if (street == null || street.isBlank()) return city;
        return street + (houseNumber == null ? "" : " " + houseNumber) + ", " + city;
    }

    public String createdAtLabel() {
        return CustomerOrderSummaryDto.formatDate(createdAt);
    }

    public String paymentStateLabel() {
        return paymentMethod.stateLabel(paidAt != null, status);
    }
}