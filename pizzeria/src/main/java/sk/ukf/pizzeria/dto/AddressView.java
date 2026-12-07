package sk.ukf.pizzeria.dto;

import sk.ukf.pizzeria.entity.Address;

public record AddressView(Long id, String street, String houseNumber, String city,
                          String postalCode, String country, String apartment,
                          String deliveryNote, boolean defaultAddress) {

    public static AddressView from(Address address) {
        return new AddressView(address.getId(), address.getStreet(), address.getHouseNumber(),
                address.getCity(), address.getPostalCode(), address.getCountry(),
                address.getApartment(), address.getDeliveryNote(), address.isDefaultAddress());
    }
}