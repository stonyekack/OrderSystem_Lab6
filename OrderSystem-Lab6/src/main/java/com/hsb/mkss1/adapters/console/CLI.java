package com.hsb.mkss1.adapters.console;

import com.hsb.mkss1.adapters.console.util.Input;
import com.hsb.mkss1.adapters.persistence.InMemoryOrderRepository;
import com.hsb.mkss1.usecases.OrderInteractor;
import com.hsb.mkss1.usecases.input.AddLineItemInputData;
import com.hsb.mkss1.usecases.input.CreateOrderInputData;
import com.hsb.mkss1.usecases.input.OrderInputBoundary;
import com.hsb.mkss1.usecases.input.PurchaseOrderInputData;
import com.hsb.mkss1.usecases.output.LineItemOutputData;
import com.hsb.mkss1.usecases.output.OrderOutputData;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Console interface adapter. Like the REST controller it calls the order service (OrderInputBoundary)
 * and formats the returned data; business errors arrive as exceptions. It is NOT started by the Spring Boot
 * application: run {@link #main(String[])} to use it with an in-memory repository.
 */
public class CLI {
    private final OrderInputBoundary orders;

    public CLI(OrderInputBoundary orders) {
        this.orders = Objects.requireNonNull(orders);
    }

    public static void main(String[] args) {
        new CLI(new OrderInteractor(new InMemoryOrderRepository())).run();
    }

    public void run() {
        try {
            System.out.println("Customer name: ");
            OrderOutputData order = call(() -> orders.createOrder(new CreateOrderInputData(Input.readString())));
            while (order == null) {
                System.out.println("Customer name: ");
                order = call(() -> orders.createOrder(new CreateOrderInputData(Input.readString())));
            }
            long orderId = order.orderId();
            boolean purchased = false;
            while (!purchased) {
                System.out.println("\nOrder " + orderId + " - what would you like to do?");
                System.out.println("(0) Purchase order  (1) Add line item  (2) Remove line item  (3) Show order");
                switch (Input.readInt()) {
                    case 0 -> purchased = purchase(orderId);
                    case 1 -> addLineItem(orderId);
                    case 2 -> removeLineItem(orderId);
                    case 3 -> show(call(() -> orders.getOrder(orderId)));
                    default -> System.out.println("Invalid choice. Please select 0-3.");
                }
            }
        } catch (NoSuchElementException exception) {
            // Closing console input exits.
        }
    }

    private boolean purchase(long orderId) {
        OrderOutputData result = call(() -> orders.purchaseOrder(new PurchaseOrderInputData(orderId)));
        if (result == null) {
            return false;
        }
        System.out.println("\nPurchased!");
        show(result);
        return true;
    }

    private void addLineItem(long orderId) {
        System.out.println("Name: ");
        String name = Input.readString();
        if (name == null) throw new NoSuchElementException("Input closed");
        System.out.println("Unit price (in cents): ");
        int price = Input.readInt();
        System.out.println("Quantity: ");
        int quantity = Input.readInt();
        LineItemOutputData item = call(() -> orders.addLineItem(new AddLineItemInputData(orderId, name, price, quantity)));
        if (item != null) {
            System.out.println("Added line item " + item.id() + ".");
        }
    }

    private void removeLineItem(long orderId) {
        System.out.println("Line item id: ");
        long lineItemId = Input.readInt();
        OrderOutputData order = call(() -> orders.removeLineItem(orderId, lineItemId));
        if (order != null) {
            show(order);
        }
    }

    private static void show(OrderOutputData order) {
        if (order == null) return;
        System.out.println("Order " + order.orderId() + " of " + order.customerName() + " [" + order.status() + "]");
        for (LineItemOutputData item : order.items()) {
            System.out.println("  #" + item.id() + ": " + item.quantity() + " * " + item.name() + " = "
                    + price(item.totalPriceInCents()));
        }
        System.out.println("  Sum: " + price(order.lumpSumInCents()));
        if (order.checkoutAt() != null) System.out.println("  Checkout at: " + order.checkoutAt());
    }

    private static String price(int cents) {
        return (cents / 100) + "." + (cents % 100 < 10 ? "0" : "") + (cents % 100) + " EUR";
    }

    /** Runs a service call; business errors (exceptions) are printed instead of propagated. */
    private static <T> T call(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (RuntimeException exception) {
            if (exception instanceof NoSuchElementException) throw exception;
            System.out.println("Error: " + exception.getMessage());
            return null;
        }
    }
}
