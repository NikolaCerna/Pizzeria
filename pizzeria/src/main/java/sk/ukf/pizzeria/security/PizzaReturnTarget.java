package sk.ukf.pizzeria.security;

public final class PizzaReturnTarget {
    private PizzaReturnTarget() {
    }

    public static String validSlug(String slug) {
        return slug != null && slug.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,99}")
                ? slug : null;
    }
}