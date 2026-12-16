package com.hsb.mkss1.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTests {

    private static Order orderWithIds(long... ids) {
        Order order = new Order("Alice");
        for (long id : ids) {
            order.addItem(new LineItem(id, "Item " + id, 100, 1));
        }
        return order;
    }

    @Test
    void newOrderIsEmptyAndHasCustomerName() {
        Order order = new Order("  Alice  ");
        assertEquals(OrderStatus.EMPTY, order.getStatus());
        assertEquals("Alice", order.getCustomerName());
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getCheckoutAt());
        assertNull(order.getId());
    }

    @Test
    void customerNameIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> new Order(null));
        assertThrows(IllegalArgumentException.class, () -> new Order("   "));
        assertThrows(IllegalArgumentException.class, () -> new Order("x".repeat(101)));
    }

    @Test
    void lineItemValidation() {
        assertThrows(IllegalArgumentException.class, () -> new LineItem(" ", 100, 1));
        assertThrows(IllegalArgumentException.class, () -> new LineItem("Pen", -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LineItem("Pen", 100, 0));
        assertEquals(450, new LineItem("Pen", 150, 3).getTotalPriceInCents());
    }

    @Test
    void addingItemMakesOrderInPreparation() {
        Order order = new Order("Alice");
        order.addItem(new LineItem("Pen", 150, 2));
        assertEquals(OrderStatus.IN_PREPARATION, order.getStatus());
        assertEquals(300, order.getLumpSum());
    }

    @Test
    void removingLastItemMakesOrderEmptyAgain() {
        Order order = orderWithIds(1, 2);
        order.removeItem(1);
        assertEquals(OrderStatus.IN_PREPARATION, order.getStatus());
        order.removeItem(2);
        assertEquals(OrderStatus.EMPTY, order.getStatus());
    }

    @Test
    void removingUnknownItemFails() {
        Order order = orderWithIds(1);
        assertThrows(LineItemNotFoundException.class, () -> order.removeItem(99));
        assertThrows(LineItemNotFoundException.class, () -> order.getItem(99));
    }

    @Test
    void purchaseCommitsOrderAndSetsCheckoutDate() {
        Order order = orderWithIds(1);
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        order.purchase();
        assertEquals(OrderStatus.COMMITTED, order.getStatus());
        assertNotNull(order.getCheckoutAt());
        assertTrue(order.getCheckoutAt().isAfter(before));
    }

    @Test
    void emptyOrderCannotBePurchased() {
        Order order = new Order("Alice");
        assertThrows(InvalidOrderStateException.class, order::purchase);
        assertEquals(OrderStatus.EMPTY, order.getStatus());
    }

    @Test
    void purchasedOrderCannotBePurchasedAgain() {
        Order order = orderWithIds(1);
        order.purchase();
        assertThrows(InvalidOrderStateException.class, order::purchase);
    }

    @Test
    void committedOrderIsFrozen() {
        Order order = orderWithIds(1);
        order.purchase();
        assertThrows(InvalidOrderStateException.class, () -> order.addItem(new LineItem("Pen", 1, 1)));
        assertThrows(InvalidOrderStateException.class, () -> order.removeItem(1));
        assertEquals(1, order.getItems().size());
    }

    @Test
    void warehouseStatusesAreAlsoFrozenAndNotPurchasable() {
        for (OrderStatus status : List.of(OrderStatus.ACCEPTED, OrderStatus.REJECTED)) {
            Order order = Order.restore(5L, "Alice", status, List.of(new LineItem(1L, "Pen", 1, 1)),
                    LocalDateTime.now());
            assertThrows(InvalidOrderStateException.class, () -> order.addItem(new LineItem("x", 1, 1)));
            assertThrows(InvalidOrderStateException.class, order::purchase);
        }
    }
}
