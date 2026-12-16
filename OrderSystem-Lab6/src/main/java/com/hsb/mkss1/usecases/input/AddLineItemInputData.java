package com.hsb.mkss1.usecases.input;

/** INPUT DATA: add a line item to an order. */
public record AddLineItemInputData(long orderId, String name, int unitPriceInCents, int quantity) { }
