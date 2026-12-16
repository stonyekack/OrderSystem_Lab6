package com.hsb.mkss1.adapters.rest;

import com.hsb.mkss1.adapters.rest.dto.LineItemResponse;
import com.hsb.mkss1.adapters.rest.dto.OrderResponse;
import com.hsb.mkss1.usecases.output.LineItemOutputData;
import com.hsb.mkss1.usecases.output.OrderOutputData;
import java.util.List;

/** Converts the use case's output data into REST representations (resource model). */
final class RestMapper {
    private RestMapper() { }

    static LineItemResponse toResponse(LineItemOutputData item) {
        return new LineItemResponse(item.id(), item.name(), item.unitPriceInCents(), item.quantity(),
                item.totalPriceInCents());
    }

    static List<LineItemResponse> toLineItemResponses(List<LineItemOutputData> items) {
        return items.stream().map(RestMapper::toResponse).toList();
    }

    static OrderResponse toResponse(OrderOutputData order) {
        return new OrderResponse(order.orderId(), order.customerName(), order.status(),
                toLineItemResponses(order.items()), order.lumpSumInCents(), order.checkoutAt());
    }
}
