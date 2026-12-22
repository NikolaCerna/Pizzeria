package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.entity.Address;

import java.math.BigDecimal;

public record AddressView(
        Long id,
        String street,
        String houseNumber,
        String city,
        String postalCode,
        String country,
        String apartment,
        String deliveryNote,
        boolean defaultAddress,
        BigDecimal latitude,
        BigDecimal longitude
) {

    public static AddressView from(Address address) {

        return new AddressView(
                address.getId(),
                address.getStreet(),
                address.getHouseNumber(),
                address.getCity(),
                address.getPostalCode(),
                address.getCountry(),
                address.getApartment(),
                address.getDeliveryNote(),
                address.isDefaultAddress(),
                address.getLatitude(),
                address.getLongitude()
        );
    }

    public String mapUrl() {

        if (latitude == null || longitude == null) {
            return null;
        }

        return "https://www.google.com/maps/search/?api=1&query="
                + latitude.toPlainString()
                + "%2C"
                + longitude.toPlainString();
    }
}