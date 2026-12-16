package com.hsb.mkss1.adapters.rest;

import com.hsb.mkss1.adapters.rest.dto.AddLineItemRequest;
import com.hsb.mkss1.adapters.rest.dto.CreateOrderRequest;
import com.hsb.mkss1.adapters.rest.dto.LineItemResponse;
import com.hsb.mkss1.adapters.rest.dto.OrderResponse;
import com.hsb.mkss1.adapters.rest.dto.PurchaseRequest;
import com.hsb.mkss1.usecases.input.AddLineItemInputData;
import com.hsb.mkss1.usecases.input.CreateOrderInputData;
import com.hsb.mkss1.usecases.input.OrderInputBoundary;
import com.hsb.mkss1.usecases.input.PurchaseOrderInputData;
import com.hsb.mkss1.usecases.output.LineItemOutputData;
import com.hsb.mkss1.usecases.output.OrderOutputData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * REST controller = interface adapter (ring 3). It only translates HTTP <-> use case calls: it calls the
 * order service (OrderInputBoundary) and builds the HTTP response from the returned data. Business errors
 * are thrown as exceptions by the service and translated to HTTP status codes in GlobalExceptionHandler.
 *
 * Resource model:  /orders  ->  /orders/{orderId}  ->  /orders/{orderId}/line-items/{lineItemId}
 *                  plus the action resource  POST /orders/{orderId}/purchase
 */
@RestController
@RequestMapping(value = "/orders", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Orders", description = "Create, read and purchase orders and manage their line items.")
public class OrderController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String PROBLEM = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

    private final OrderInputBoundary orders;

    public OrderController(OrderInputBoundary orders) {
        this.orders = orders;
    }

    // ------------------------------------------------------------------ orders

    @GetMapping
    @Operation(summary = "List all orders",
            description = "Returns all orders including their line items (empty list if there are none).")
    @ApiResponse(responseCode = "200", description = "All orders.",
            content = @Content(mediaType = JSON, array = @ArraySchema(schema = @Schema(implementation = OrderResponse.class))))
    public List<OrderResponse> getAllOrders() {
        return orders.getAllOrders().stream().map(RestMapper::toResponse).toList();
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get an order", description = "Returns the order with the given id including its line items.")
    @ApiResponse(responseCode = "200", description = "The order.",
            content = @Content(mediaType = JSON, schema = @Schema(implementation = OrderResponse.class)))
    @ApiResponse(responseCode = "400", description = "The id is not a number.", content = @Content(mediaType = PROBLEM,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No order with this id exists.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public OrderResponse getOrder(
            @Parameter(description = "Id of the order.", example = "1") @PathVariable long orderId) {
        return RestMapper.toResponse(orders.getOrder(orderId));
    }

    @PostMapping(consumes = JSON)
    @Operation(summary = "Create an order",
            description = "Creates a new order for the given customer. The order starts with status EMPTY and "
                    + "has no line items.")
    @ApiResponse(responseCode = "201", description = "The order was created. The Location header points to it.",
            content = @Content(mediaType = JSON, schema = @Schema(implementation = OrderResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request body (e.g. missing or blank customerName).",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderOutputData created = orders.createOrder(new CreateOrderInputData(request.customerName()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.orderId())
                .toUri();
        return ResponseEntity.created(location).body(RestMapper.toResponse(created));
    }

    @DeleteMapping("/{orderId}")
    @Operation(summary = "Delete an order", description = "Deletes the order together with all its line items.")
    @ApiResponse(responseCode = "204", description = "The order was deleted.")
    @ApiResponse(responseCode = "404", description = "No order with this id exists.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> deleteOrder(
            @Parameter(description = "Id of the order.", example = "1") @PathVariable long orderId) {
        orders.deleteOrder(orderId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{orderId}/purchase")
    @Operation(summary = "Purchase (finish) an order",
            description = "Commits the order: status becomes COMMITTED and the checkout date is set. Only an order "
                    + "in status IN_PREPARATION can be purchased. The (optional) body is reserved for future "
                    + "purchase details such as payment method, delivery service or coupon code.")
    @ApiResponse(responseCode = "200", description = "The committed order.",
            content = @Content(mediaType = JSON, schema = @Schema(implementation = OrderResponse.class)))
    @ApiResponse(responseCode = "404", description = "No order with this id exists.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "The order is not IN_PREPARATION (it is empty or has already been purchased).",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public OrderResponse purchaseOrder(
            @Parameter(description = "Id of the order.", example = "1") @PathVariable long orderId,
            @RequestBody(required = false) PurchaseRequest request) {
        PurchaseOrderInputData input = request == null ? new PurchaseOrderInputData(orderId)
                : new PurchaseOrderInputData(orderId, request.paymentMethod(), request.deliveryService(),
                        request.couponCode());
        return RestMapper.toResponse(orders.purchaseOrder(input));
    }

    // -------------------------------------------------------------- line items

    @GetMapping("/{orderId}/line-items")
    @Operation(summary = "List the line items of an order")
    @ApiResponse(responseCode = "200", description = "The line items of the order (empty list if there are none).",
            content = @Content(mediaType = JSON, array = @ArraySchema(schema = @Schema(implementation = LineItemResponse.class))))
    @ApiResponse(responseCode = "404", description = "No order with this id exists.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public List<LineItemResponse> getLineItems(
            @Parameter(description = "Id of the order.", example = "1") @PathVariable long orderId) {
        return RestMapper.toLineItemResponses(orders.getLineItems(orderId));
    }

    @GetMapping("/{orderId}/line-items/{lineItemId}")
    @Operation(summary = "Get one line item of an order")
    @ApiResponse(responseCode = "200", description = "The line item.",
            content = @Content(mediaType = JSON, schema = @Schema(implementation = LineItemResponse.class)))
    @ApiResponse(responseCode = "404", description = "The order or the line item does not exist.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public LineItemResponse getLineItem(
            @Parameter(description = "Id of the order.", example = "1") @PathVariable long orderId,
            @Parameter(description = "Id of the line item.", example = "1") @PathVariable long lineItemId) {
        return RestMapper.toResponse(orders.getLineItem(orderId, lineItemId));
    }

    @PostMapping(value = "/{orderId}/line-items", consumes = JSON)
    @Operation(summary = "Add a line item to an order",
            description = "Adds a new line item. The order's status becomes IN_PREPARATION. Only possible as long "
                    + "as the order has not been purchased.")
    @ApiResponse(responseCode = "201", description = "The line item was added. The Location header points to it.",
            content = @Content(mediaType = JSON, schema = @Schema(implementation = LineItemResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request body (blank name, negative price, quantity < 1).",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No order with this id exists.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The order has already been purchased.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<LineItemResponse> addLineItem(
            @Parameter(description = "Id of the order.", example = "1") @PathVariable long orderId,
            @Valid @RequestBody AddLineItemRequest request) {
        LineItemOutputData created = orders.addLineItem(new AddLineItemInputData(orderId, request.name(),
                request.unitPriceInCents(), request.quantity()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(RestMapper.toResponse(created));
    }

    @DeleteMapping("/{orderId}/line-items/{lineItemId}")
    @Operation(summary = "Remove a line item from an order",
            description = "Removes the line item. If it was the last one, the order's status becomes EMPTY again. "
                    + "Only possible as long as the order has not been purchased. Returns the updated order.")
    @ApiResponse(responseCode = "200", description = "The updated order.",
            content = @Content(mediaType = JSON, schema = @Schema(implementation = OrderResponse.class)))
    @ApiResponse(responseCode = "404", description = "The order or the line item does not exist.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The order has already been purchased.",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public OrderResponse removeLineItem(
            @Parameter(description = "Id of the order.", example = "1") @PathVariable long orderId,
            @Parameter(description = "Id of the line item.", example = "1") @PathVariable long lineItemId) {
        return RestMapper.toResponse(orders.removeLineItem(orderId, lineItemId));
    }
}
