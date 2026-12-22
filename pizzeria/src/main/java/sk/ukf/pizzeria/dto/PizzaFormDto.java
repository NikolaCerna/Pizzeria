package sk.ukf.pizzeria.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.ArrayList;
import java.util.List;

public class PizzaFormDto {

    @NotBlank(message = "Zadajte názov pizze.")
    @Size(max = 45,
            message = "Názov môže mať najviac 45 znakov.")
    private String name;

    private boolean available = true;

    @NotNull(message = "Vyberte základ pizze.")
    private Long baseIngredientId;

    private List<@NotNull @Positive Long> ingredientIds =
            new ArrayList<>();

    private List<@NotNull @Positive Long> tagIds =
            new ArrayList<>();

    @Valid
    @NotNull
    private List<@NotNull PizzaVariantFormDto> variants =
            new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public Long getBaseIngredientId() {
        return baseIngredientId;
    }

    public void setBaseIngredientId(Long baseIngredientId) {
        this.baseIngredientId = baseIngredientId;
    }

    public List<Long> getIngredientIds() {
        return ingredientIds;
    }

    public void setIngredientIds(List<Long> ingredientIds) {
        this.ingredientIds = ingredientIds;
    }

    public List<Long> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<Long> tagIds) {
        this.tagIds = tagIds;
    }

    public List<PizzaVariantFormDto> getVariants() {
        return variants;
    }

    public void setVariants(
            List<PizzaVariantFormDto> variants
    ) {
        this.variants = variants;
    }
}