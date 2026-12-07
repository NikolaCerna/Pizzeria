package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AddressForm {
    @NotBlank(message = "Zadajte ulicu.")
    @Size(max = 150, message = "Najviac 150 znakov.")
    private String street;

    @NotBlank(message = "Zadajte číslo domu.")
    @Size(max = 45, message = "Najviac 45 znakov.")
    private String houseNumber;

    @NotBlank(message = "Zadajte mesto alebo obec.")
    @Size(max = 45, message = "Najviac 45 znakov.")
    private String city;

    @NotBlank(message = "Zadajte PSČ.")
    @Size(max = 45, message = "Najviac 45 znakov.")
    private String postalCode;

    @NotBlank(message = "Zadajte krajinu.")
    @Size(max = 45, message = "Najviac 45 znakov.")
    private String country;

    @Size(max = 45, message = "Najviac 45 znakov.")
    private String apartment;

    @Size(max = 500, message = "Najviac 500 znakov.")
    private String deliveryNote;

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street == null ? null : street.strip();
    }

    public String getHouseNumber() {
        return houseNumber;
    }

    public void setHouseNumber(String houseNumber) {
        this.houseNumber = houseNumber == null ? null : houseNumber.strip();
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city == null ? null : city.strip();
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode == null ? null : postalCode.strip();
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country == null ? null : country.strip();
    }

    public String getApartment() {
        return apartment;
    }

    public void setApartment(String apartment) {
        this.apartment = apartment == null ? null : apartment.strip();
    }

    public String getDeliveryNote() {
        return deliveryNote;
    }

    public void setDeliveryNote(String deliveryNote) {
        this.deliveryNote = deliveryNote == null ? null : deliveryNote.strip();
    }
}