package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.enums.OrderStatus;
import sk.ukf.pizzeria.enums.PaymentMethod;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

public record CourierOrderSummaryDto(Long id, String orderNumber, LocalDateTime createdAt,
                                     OrderStatus status, BigDecimal totalPrice, String city, String street, String houseNumber,
                                     PaymentMethod paymentMethod, LocalDateTime paidAt,
                                     String postalCode, String country, Long quantity) {
    public long totalQuantity() {
        return quantity == null ? 0L : quantity;
    }

    public String streetLabel() {
        if (street == null || street.isBlank()) return city == null ? "Adresa nie je evidovaná" : city;
        return street + (houseNumber == null ? "" : " " + houseNumber);
    }

    public String mapUrl() {
        if (city == null || street == null || houseNumber == null) return null;
        String destination = streetLabel() + ", " + (postalCode == null ? "" : postalCode + " ")
                + city + (country == null ? "" : ", " + country);
        return "https://www.google.com/maps/dir/?api=1&destination="
                + URLEncoder.encode(destination, StandardCharsets.UTF_8);
    }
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