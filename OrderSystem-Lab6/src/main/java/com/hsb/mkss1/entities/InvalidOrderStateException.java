package com.hsb.mkss1.entities;

/** Domain exception: the requested action is not allowed in the order's current status. */
public class InvalidOrderStateException extends RuntimeException {
    public InvalidOrderStateException(String message) {
        super(message);
    }
}
