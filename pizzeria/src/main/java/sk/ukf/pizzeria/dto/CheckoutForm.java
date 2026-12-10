package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import sk.ukf.pizzeria.enums.PaymentMethod;

import java.math.BigDecimal;

public class CheckoutForm {

    @NotNull(message = "Vyberte doručovaciu adresu.")
    @Positive(message = "Vyberte platnú doručovaciu adresu.")
    private Long addressId;

    @NotBlank(message = "Zadajte meno príjemcu.")
    @Size(max = 150, message = "Meno môže mať najviac 150 znakov.")
    private String recipientName;

    @NotBlank(message = "Zadajte telefónne číslo.")
    @Pattern(regexp = "[+]?[0-9]{6,15}", message = "Zadajte 6 až 15 číslic, prípadne s predvoľbou +, bez medzier.")
    private String phone;

    @NotNull(message = "Vyberte spôsob platby.")
    private PaymentMethod paymentMethod = PaymentMethod.CASH;

    // Only used to detect a changed total, never as the order price.
    @NotNull(message = "Skontrolujte aktuálnu cenu objednávky.")
    @DecimalMin(value = "0.00", message = "Skontrolujte aktuálnu cenu objednávky.")
    @Digits(integer = 8, fraction = 2, message = "Skontrolujte aktuálnu cenu objednávky.")
    private BigDecimal quotedTotal;

    public Long getAddressId() {
        return addressId;
    }

    public void setAddressId(Long addressId) {
        this.addressId = addressId;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName == null ? null : recipientName.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? null : phone.trim();
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public BigDecimal getQuotedTotal() {
        return quotedTotal;
    }

    public void setQuotedTotal(BigDecimal quotedTotal) {
        this.quotedTotal = quotedTotal;
    }
}