package com.hsb.mkss1.entities;

/** Domain exception: the order has no line item with the given id. */
public class LineItemNotFoundException extends RuntimeException {
    public LineItemNotFoundException(Long orderId, long lineItemId) {
        super("Line item with id " + lineItemId + " not found in order " + orderId + ".");
    }
}
