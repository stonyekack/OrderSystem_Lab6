package com.hsb.mkss1.entities;

/** Life cycle of an order. */
public enum OrderStatus {
    /** Initial status: no line items ("empty shopping cart"). */
    EMPTY,
    /** At least one line item, not purchased yet. */
    IN_PREPARATION,
    /** Purchased; not yet processed by the warehouse. */
    COMMITTED,
    /** Processed and accepted by the warehouse. */
    ACCEPTED,
    /** Processed and rejected by the warehouse (e.g. insufficient stock). */
    REJECTED;

    /** Line items may only be added/removed as long as the order has not been committed. */
    public boolean allowsLineItemChanges() {
        return this == EMPTY || this == IN_PREPARATION;
    }
}
