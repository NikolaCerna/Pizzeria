package sk.ukf.pizzeria.exception;

public class CartException extends RuntimeException {

    private final String field;

    public CartException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}