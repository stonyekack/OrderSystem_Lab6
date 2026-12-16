package com.hsb.mkss1.entities;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * ENTITY: an order of one customer, consisting of line items.
 * Enterprise business rules:
 * <ul>
 *   <li>status EMPTY &lt;-&gt; IN_PREPARATION is derived from the line items,</li>
 *   <li>line items can only be added/removed while the order is not committed,</li>
 *   <li>only an IN_PREPARATION order can be purchased (-> COMMITTED, checkout date set).</li>
 * </ul>
 */
public class Order {
    public static final int MAX_CUSTOMER_NAME_LENGTH = 100;

    private final Long id; // assigned by the repository (null until stored)
    private final String customerName;
    private OrderStatus status;
    private final List<LineItem> items = new ArrayList<>();
    private LocalDateTime checkoutAt;

    /** Creates a new, empty order for a customer. */
    public Order(String customerName) {
        this(null, customerName, OrderStatus.EMPTY, List.of(), null);
    }

    private Order(Long id, String customerName, OrderStatus status, List<LineItem> items, LocalDateTime checkoutAt) {
        if (customerName == null || customerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        if (customerName.trim().length() > MAX_CUSTOMER_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Customer name must not be longer than " + MAX_CUSTOMER_NAME_LENGTH + " characters.");
        }
        this.id = id;
        this.customerName = customerName.trim();
        this.status = Objects.requireNonNull(status, "status");
        this.items.addAll(items);
        this.checkoutAt = checkoutAt;
    }

    /** Rebuilds an order from stored data (used by repositories; no business rule is applied). */
    public static Order restore(Long id, String customerName, OrderStatus status, List<LineItem> items,
                                LocalDateTime checkoutAt) {
        return new Order(id, customerName, status, items, checkoutAt);
    }

    public Long getId() { return id; }
    public String getCustomerName() { return customerName; }
    public OrderStatus getStatus() { return status; }
    public LocalDateTime getCheckoutAt() { return checkoutAt; }

    public List<LineItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public int getLumpSum() {
        int sum = 0;
        for (LineItem item : items) {
            sum += item.getTotalPriceInCents();
        }
        return sum;
    }

    public LineItem getItem(long lineItemId) {
        for (LineItem item : items) {
            if (item.getId() != null && item.getId() == lineItemId) {
                return item;
            }
        }
        throw new LineItemNotFoundException(id, lineItemId);
    }

    public void addItem(LineItem item) {
        Objects.requireNonNull(item, "Cannot add a null item to an order");
        requireLineItemChangesAllowed();
        items.add(item);
        status = OrderStatus.IN_PREPARATION;
    }

    public void removeItem(long lineItemId) {
        requireLineItemChangesAllowed();
        LineItem item = getItem(lineItemId); // throws LineItemNotFoundException
        items.remove(item);
        if (items.isEmpty()) {
            status = OrderStatus.EMPTY;
        }
    }

    /** Purchases the order: only possible in status IN_PREPARATION. */
    public void purchase() {
        if (status == OrderStatus.EMPTY) {
            throw new InvalidOrderStateException(
                    "Order " + id + " is empty. Add at least one line item before purchasing.");
        }
        if (status != OrderStatus.IN_PREPARATION) {
            throw new InvalidOrderStateException(
                    "Order " + id + " has already been purchased (status " + status + ").");
        }
        status = OrderStatus.COMMITTED;
        checkoutAt = LocalDateTime.now();
    }

    private void requireLineItemChangesAllowed() {
        if (!status.allowsLineItemChanges()) {
            throw new InvalidOrderStateException("Order " + id + " has status " + status
                    + ". Line items can only be added or removed before the order is purchased.");
        }
    }
}
