package com.hsb.mkss1.entities;

/**
 * ENTITY: one line of an order (product name, unit price, quantity).
 * Immutable. The id is null until the repository has stored the order; it identifies the line item within its order.
 */
public final class LineItem {
    public static final int MAX_NAME_LENGTH = 255;

    private final Long id;
    private final String name;
    private final int unitPriceInCents;
    private final int quantity;

    /** New line item (no id yet). */
    public LineItem(String name, int unitPriceInCents, int quantity) {
        this(null, name, unitPriceInCents, quantity);
    }

    /** Existing line item (used by repositories when they rebuild stored items). */
    public LineItem(Long id, String name, int unitPriceInCents, int quantity) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Name must not be longer than " + MAX_NAME_LENGTH + " characters.");
        }
        if (unitPriceInCents < 0 || quantity <= 0) {
            throw new IllegalArgumentException("Price must be nonnegative and quantity must be positive.");
        }
        this.id = id;
        this.name = name.trim();
        this.unitPriceInCents = unitPriceInCents;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getUnitPriceInCents() { return unitPriceInCents; }
    public int getQuantity() { return quantity; }

    public int getTotalPriceInCents() {
        return unitPriceInCents * quantity;
    }

    @Override
    public String toString() {
        return quantity + " * " + name;
    }
}
