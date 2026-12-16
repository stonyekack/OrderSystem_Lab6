package com.hsb.mkss1.usecases.input;

/**
 * INPUT DATA: purchase an order.
 * paymentMethod, deliveryService and couponCode are reserved for future use: they are already part of the
 * use case input (so the API does not have to change later) but are not evaluated yet. All may be null.
 */
public record PurchaseOrderInputData(long orderId, String paymentMethod, String deliveryService,
                                     String couponCode) {
    public PurchaseOrderInputData(long orderId) {
        this(orderId, null, null, null);
    }
}
