package com.hsb.mkss1.entities;

/** Domain exception: no order with the given id exists. */
public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException(long orderId) {
        super("Order with id " + orderId + " not found.");
    }
}
