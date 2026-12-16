package com.hsb.mkss1.adapters.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Data of a line item to be added to an order.")
public record AddLineItemRequest(
        @Schema(description = "Product name.", example = "Espresso machine",
                requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 255)
        @NotBlank @Size(max = 255) String name,
        @Schema(description = "Price of one unit in cents (>= 0).", example = "14999",
                requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0")
        @NotNull @Min(0) Integer unitPriceInCents,
        @Schema(description = "Number of units (>= 1).", example = "2",
                requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1")
        @NotNull @Min(1) Integer quantity) {
}
