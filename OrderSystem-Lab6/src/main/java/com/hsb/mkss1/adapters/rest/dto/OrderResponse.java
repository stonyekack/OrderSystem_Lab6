package com.hsb.mkss1.adapters.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

@Schema(name = "Order", description = "An order of one customer, including its line items.")
public record OrderResponse(
        @Schema(description = "Id of the order (unique, assigned by the server).", example = "1") long id,
        @Schema(description = "Name of the customer who owns the order.", example = "Alice Example")
        String customerName,
        @Schema(description = "Status of the order: EMPTY (no line items), IN_PREPARATION (at least one line item, "
                + "not purchased), COMMITTED (purchased), ACCEPTED / REJECTED (processed by the warehouse).",
                allowableValues = {"EMPTY", "IN_PREPARATION", "COMMITTED", "ACCEPTED", "REJECTED"},
                example = "IN_PREPARATION")
        String status,
        @Schema(description = "The order's line items (empty if the order is EMPTY).") List<LineItemResponse> lineItems,
        @Schema(description = "Sum of all line item totals, in cents.", example = "29998") int totalPriceInCents,
        @Schema(description = "Time of purchase; null as long as the order has not been purchased.",
                nullable = true, example = "2026-12-11T09:45:00") LocalDateTime checkoutAt) {
}
