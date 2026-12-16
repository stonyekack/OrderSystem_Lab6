package com.hsb.mkss1.usecases.input;

import com.hsb.mkss1.usecases.output.LineItemOutputData;
import com.hsb.mkss1.usecases.output.OrderOutputData;
import java.util.List;

/**
 * INPUT BOUNDARY (the "order service"): all use cases of the order system.
 * Results are returned directly (there is no OutputBoundary any more), so a REST controller can build its
 * HTTP response from the return value. Business errors are reported with exceptions:
 * OrderNotFoundException / LineItemNotFoundException / InvalidOrderStateException (package entities) and
 * IllegalArgumentException for invalid input.
 */
public interface OrderInputBoundary {
    List<OrderOutputData> getAllOrders();

    OrderOutputData getOrder(long orderId);

    List<LineItemOutputData> getLineItems(long orderId);

    LineItemOutputData getLineItem(long orderId, long lineItemId);

    OrderOutputData createOrder(CreateOrderInputData input);

    /** Returns the newly created line item (with its generated id). */
    LineItemOutputData addLineItem(AddLineItemInputData input);

    /** Returns the updated order (its status may switch back to EMPTY). */
    OrderOutputData removeLineItem(long orderId, long lineItemId);

    void deleteOrder(long orderId);

    /** Returns the committed order. */
    OrderOutputData purchaseOrder(PurchaseOrderInputData input);
}
