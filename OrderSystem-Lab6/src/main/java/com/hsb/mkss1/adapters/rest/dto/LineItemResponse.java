package com.hsb.mkss1.adapters.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LineItem", description = "One line of an order.")
public record LineItemResponse(
        @Schema(description = "Id of the line item (unique, assigned by the server).", example = "7") long id,
        @Schema(description = "Product name.", example = "Espresso machine") String name,
        @Schema(description = "Price of one unit in cents.", example = "14999") int unitPriceInCents,
        @Schema(description = "Number of units.", example = "2") int quantity,
        @Schema(description = "unitPriceInCents * quantity, in cents.", example = "29998") int totalPriceInCents) {
}
