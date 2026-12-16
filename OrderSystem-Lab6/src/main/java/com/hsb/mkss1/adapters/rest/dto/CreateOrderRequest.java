package com.hsb.mkss1.adapters.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data needed to create a new (empty) order.")
public record CreateOrderRequest(
        @Schema(description = "Name of the customer who places the order.", example = "Alice Example",
                requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 100)
        @NotBlank @Size(max = 100) String customerName) {
}
