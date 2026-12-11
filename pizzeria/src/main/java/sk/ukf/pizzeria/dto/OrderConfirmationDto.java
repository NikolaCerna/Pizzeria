package sk.ukf.pizzeria.dto;

import java.math.BigDecimal;

public record OrderConfirmationDto(
        String orderNumber,
        String recipientName,
        String phone,
        String address,
        String apartment,
        String deliveryNote,
        String paymentLabel,
        String paymentStateLabel,
        BigDecimal totalPrice
) {
}