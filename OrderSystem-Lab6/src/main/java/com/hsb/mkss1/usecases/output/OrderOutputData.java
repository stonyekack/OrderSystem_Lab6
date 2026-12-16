package com.hsb.mkss1.usecases.output;

import java.time.LocalDateTime;
import java.util.List;

/** OUTPUT DATA: snapshot of an order. checkoutAt is null until the order has been purchased. */
public record OrderOutputData(long orderId, String customerName, String status, List<LineItemOutputData> items,
                              int lumpSumInCents, LocalDateTime checkoutAt) {
    public OrderOutputData {
        items = List.copyOf(items);
    }
}
