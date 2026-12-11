package sk.ukf.pizzeria.exception;

public class CheckoutException extends RuntimeException {

    private final String field;

    public CheckoutException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}