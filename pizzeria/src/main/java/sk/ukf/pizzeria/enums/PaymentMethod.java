package sk.ukf.pizzeria.enums;

public enum PaymentMethod {
    CASH,
    CARD;

    public String label() {
        return this == CASH ? "Hotovosť pri doručení" : "Kartou";
    }

    public String stateLabel(boolean paid, OrderStatus status) {
        if (status == OrderStatus.CANCELLED) {
            // A cancelled, previously paid card order represents a full simulated refund.
            return paid && this == CARD ? "Platba vrátená (simulácia)" : "Bez úhrady";
        }
        if (!paid) {
            return "Neuhradená";
        }
        return this == CARD ? "Uhradená (simulácia)" : "Uhradená";
    }
}