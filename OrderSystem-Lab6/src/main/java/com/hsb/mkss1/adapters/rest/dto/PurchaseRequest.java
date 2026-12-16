package com.hsb.mkss1.adapters.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Optional body of the purchase action. All fields are reserved for future use (accepted, but not evaluated yet). */
@Schema(description = "Optional purchase details. Reserved for future use: accepted, but currently not evaluated.")
public record PurchaseRequest(
        @Schema(description = "Payment method chosen by the customer (future use).", example = "CREDIT_CARD",
                nullable = true) String paymentMethod,
        @Schema(description = "Delivery service chosen by the customer (future use).", example = "DHL",
                nullable = true) String deliveryService,
        @Schema(description = "Coupon code (future use).", example = "WINTER10", nullable = true) String couponCode) {
}
