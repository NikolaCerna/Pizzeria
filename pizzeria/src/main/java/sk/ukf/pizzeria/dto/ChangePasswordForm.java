package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChangePasswordForm {

    @NotBlank(message = "Zadajte aktuálne heslo.")
    @Size(max = 72, message = "Heslo môže mať najviac 72 znakov.")
    private String currentPassword;

    @NotBlank(message = "Zadajte nové heslo.")
    @Size(min = 8, max = 72, message = "Nové heslo musí mať 8 až 72 znakov.")
    private String newPassword;

    @NotBlank(message = "Potvrďte nové heslo.")
    @Size(max = 72, message = "Potvrdenie hesla môže mať najviac 72 znakov.")
    private String confirmPassword;

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}