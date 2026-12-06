package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ProfileForm {

    @NotBlank(message = "Zadajte meno.")
    @Size(max = 45, message = "Meno môže mať najviac 45 znakov.")
    private String firstName;

    @NotBlank(message = "Zadajte priezvisko.")
    @Size(max = 45, message = "Priezvisko môže mať najviac 45 znakov.")
    private String lastName;

    @NotBlank(message = "Zadajte telefónne číslo.")
    @Size(max = 45, message = "Telefónne číslo môže mať najviac 45 znakov.")
    @Pattern(regexp = "[+]?[0-9]{6,15}", message = "Zadajte 6 až 15 číslic, prípadne s predvoľbou +, bez medzier.")
    private String phone;

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName == null ? null : firstName.trim();
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName == null ? null : lastName.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? null : phone.trim();
    }
}