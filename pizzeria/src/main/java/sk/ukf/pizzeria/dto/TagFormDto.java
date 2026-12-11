package sk.ukf.pizzeria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TagFormDto {

    @NotBlank(message = "Zadajte názov tagu.")
    @Size(max = 45,
            message = "Názov môže mať najviac 45 znakov.")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}