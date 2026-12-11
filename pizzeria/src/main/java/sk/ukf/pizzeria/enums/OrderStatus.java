package sk.ukf.pizzeria.enums;

public enum OrderStatus {
    NEW("Nová"),
    IN_PREPARATION("Pripravuje sa"),
    READY("Pripravená"),
    OUT_FOR_DELIVERY("Doručuje sa"),
    DELIVERED("Doručená"),
    CANCELLED("Zrušená");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}