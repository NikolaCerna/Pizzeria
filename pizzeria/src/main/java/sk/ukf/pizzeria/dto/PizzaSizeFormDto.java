package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.*;

public class PizzaSizeFormDto {

    @NotBlank(message = "Zadajte názov veľkosti.")
    @Size(max = 45, message = "Názov môže mať najviac 45 znakov.")
    private String name;

    @NotNull(message = "Zadajte priemer pizze.")
    @Min(value = 10, message = "Priemer musí byť aspoň 10 cm.")
    @Max(value = 100, message = "Priemer môže byť najviac 100 cm.")
    private Integer centimetres;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getCentimetres() {
        return centimetres;
    }

    public void setCentimetres(Integer centimetres) {
        this.centimetres = centimetres;
    }
}