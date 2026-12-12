package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegistrationForm {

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

    @NotBlank(message = "Zadajte e-mail.")
    @Email(regexp = ".+@[^@\\s.]+(?:\\.[^@\\s.]+)+",
            message = "Zadajte platnú e-mailovú adresu, napr. meno@domena.sk.")
    @Size(max = 255, message = "E-mail môže mať najviac 255 znakov.")
    private String email;

    @NotBlank(message = "Zadajte heslo.")
    @Size(min = 8, max = 72, message = "Heslo musí mať 8 až 72 znakov.")
    private String password;

    @NotBlank(message = "Potvrďte heslo.")
    @Size(max = 72, message = "Potvrdenie hesla môže mať najviac 72 znakov.")
    private String confirmPassword;

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName == null ? null : firstName.trim(); }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName == null ? null : lastName.trim(); }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone == null ? null : phone.trim(); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? null : email.trim(); }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}