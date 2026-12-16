package com.hsb.mkss1.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hsb.mkss1.adapters.persistence.InMemoryOrderRepository;
import com.hsb.mkss1.entities.InvalidOrderStateException;
import com.hsb.mkss1.entities.LineItemNotFoundException;
import com.hsb.mkss1.entities.OrderNotFoundException;
import com.hsb.mkss1.usecases.input.AddLineItemInputData;
import com.hsb.mkss1.usecases.input.CreateOrderInputData;
import com.hsb.mkss1.usecases.input.OrderInputBoundary;
import com.hsb.mkss1.usecases.input.PurchaseOrderInputData;
import com.hsb.mkss1.usecases.output.LineItemOutputData;
import com.hsb.mkss1.usecases.output.OrderOutputData;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderInteractorTests {

    private final OrderInputBoundary service = new OrderInteractor(new InMemoryOrderRepository());

    private long newOrder() {
        return service.createOrder(new CreateOrderInputData("Alice")).orderId();
    }

    private LineItemOutputData add(long orderId, String name, int price, int quantity) {
        return service.addLineItem(new AddLineItemInputData(orderId, name, price, quantity));
    }

    @Test
    void createOrderReturnsEmptyOrderWithIdAndCustomer() {
        OrderOutputData order = service.createOrder(new CreateOrderInputData("Alice"));
        assertEquals("Alice", order.customerName());
        assertEquals("EMPTY", order.status());
        assertTrue(order.items().isEmpty());
        assertNull(order.checkoutAt());
    }

    @Test
    void getAllOrdersReturnsAllOrdersWithTheirItems() {
        long a = newOrder();
        long b = newOrder();
        add(a, "Pen", 100, 2);
        List<OrderOutputData> all = service.getAllOrders();
        assertEquals(2, all.size());
        assertEquals(a, all.get(0).orderId());
        assertEquals(1, all.get(0).items().size());
        assertEquals(b, all.get(1).orderId());
    }

    @Test
    void addLineItemReturnsCreatedItemWithGeneratedId() {
        long orderId = newOrder();
        LineItemOutputData first = add(orderId, "Pen", 150, 2);
        LineItemOutputData second = add(orderId, "Book", 500, 1);
        assertTrue(first.id() != second.id());
        assertEquals("Book", second.name());
        assertEquals(300, first.totalPriceInCents());
        OrderOutputData order = service.getOrder(orderId);
        assertEquals("IN_PREPARATION", order.status());
        assertEquals(800, order.lumpSumInCents());
        assertEquals(2, service.getLineItems(orderId).size());
        assertEquals("Pen", service.getLineItem(orderId, first.id()).name());
    }

    @Test
    void removeLineItemUpdatesStatus() {
        long orderId = newOrder();
        LineItemOutputData a = add(orderId, "Pen", 100, 1);
        LineItemOutputData b = add(orderId, "Book", 200, 1);
        assertEquals("IN_PREPARATION", service.removeLineItem(orderId, a.id()).status());
        OrderOutputData empty = service.removeLineItem(orderId, b.id());
        assertEquals("EMPTY", empty.status());
        assertTrue(empty.items().isEmpty());
    }

    @Test
    void purchaseCommitsOrderAndReturnsIt() {
        long orderId = newOrder();
        add(orderId, "Pen", 100, 1);
        OrderOutputData committed = service.purchaseOrder(new PurchaseOrderInputData(orderId));
        assertEquals("COMMITTED", committed.status());
        assertNotNull(committed.checkoutAt());
        assertEquals("COMMITTED", service.getOrder(orderId).status()); // really stored
    }

    @Test
    void purchaseOfEmptyOrderIsRejected() {
        long orderId = newOrder();
        assertThrows(InvalidOrderStateException.class, () -> service.purchaseOrder(new PurchaseOrderInputData(orderId)));
    }

    @Test
    void purchaseTwiceIsRejected() {
        long orderId = newOrder();
        add(orderId, "Pen", 100, 1);
        service.purchaseOrder(new PurchaseOrderInputData(orderId));
        assertThrows(InvalidOrderStateException.class, () -> service.purchaseOrder(new PurchaseOrderInputData(orderId)));
    }

    @Test
    void committedOrderCannotBeChanged() {
        long orderId = newOrder();
        LineItemOutputData item = add(orderId, "Pen", 100, 1);
        service.purchaseOrder(new PurchaseOrderInputData(orderId));
        assertThrows(InvalidOrderStateException.class, () -> add(orderId, "Book", 100, 1));
        assertThrows(InvalidOrderStateException.class, () -> service.removeLineItem(orderId, item.id()));
    }

    @Test
    void unknownOrderOrLineItemIsReported() {
        long orderId = newOrder();
        assertThrows(OrderNotFoundException.class, () -> service.getOrder(999));
        assertThrows(OrderNotFoundException.class, () -> service.getLineItems(999));
        assertThrows(OrderNotFoundException.class, () -> add(999, "Pen", 1, 1));
        assertThrows(OrderNotFoundException.class, () -> service.purchaseOrder(new PurchaseOrderInputData(999)));
        assertThrows(OrderNotFoundException.class, () -> service.deleteOrder(999));
        assertThrows(LineItemNotFoundException.class, () -> service.getLineItem(orderId, 999));
        assertThrows(LineItemNotFoundException.class, () -> service.removeLineItem(orderId, 999));
    }

    @Test
    void invalidInputIsRejected() {
        long orderId = newOrder();
        assertThrows(IllegalArgumentException.class, () -> service.createOrder(new CreateOrderInputData(" ")));
        assertThrows(IllegalArgumentException.class, () -> add(orderId, "", 100, 1));
        assertThrows(IllegalArgumentException.class, () -> add(orderId, "Pen", -1, 1));
        assertThrows(IllegalArgumentException.class, () -> add(orderId, "Pen", 100, 0));
        assertEquals("EMPTY", service.getOrder(orderId).status());
    }

    @Test
    void deleteOrderRemovesItWithItsItems() {
        long orderId = newOrder();
        add(orderId, "Pen", 100, 1);
        service.deleteOrder(orderId);
        assertThrows(OrderNotFoundException.class, () -> service.getOrder(orderId));
        assertTrue(service.getAllOrders().isEmpty());
    }

    @Test
    void ordersAreIndependent() {
        long a = newOrder();
        long b = newOrder();
        add(a, "Pen", 100, 1);
        assertTrue(service.getLineItems(b).isEmpty());
        assertEquals("EMPTY", service.getOrder(b).status());
    }
}
