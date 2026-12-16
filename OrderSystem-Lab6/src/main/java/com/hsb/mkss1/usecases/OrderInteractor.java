package com.hsb.mkss1.usecases;

import com.hsb.mkss1.entities.LineItem;
import com.hsb.mkss1.entities.Order;
import com.hsb.mkss1.entities.OrderNotFoundException;
import com.hsb.mkss1.entities.OrderRepository;
import com.hsb.mkss1.usecases.input.AddLineItemInputData;
import com.hsb.mkss1.usecases.input.CreateOrderInputData;
import com.hsb.mkss1.usecases.input.OrderInputBoundary;
import com.hsb.mkss1.usecases.input.PurchaseOrderInputData;
import com.hsb.mkss1.usecases.output.LineItemOutputData;
import com.hsb.mkss1.usecases.output.OrderOutputData;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * USE CASE INTERACTOR (the order service): application-specific business rules.
 * Framework-free: knows only entities and the OrderRepository abstraction. Services return their results
 * directly; the entities' business rules throw domain exceptions that the adapters translate.
 */
public class OrderInteractor implements OrderInputBoundary {
    private final OrderRepository repository;

    public OrderInteractor(OrderRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Repository must not be null");
    }

    @Override
    public List<OrderOutputData> getAllOrders() {
        List<OrderOutputData> result = new ArrayList<>();
        for (Order order : repository.findAll()) {
            result.add(toOutputData(order));
        }
        return result;
    }

    @Override
    public OrderOutputData getOrder(long orderId) {
        return toOutputData(loadOrder(orderId));
    }

    @Override
    public List<LineItemOutputData> getLineItems(long orderId) {
        return toOutputData(loadOrder(orderId)).items();
    }

    @Override
    public LineItemOutputData getLineItem(long orderId, long lineItemId) {
        return toOutputData(loadOrder(orderId).getItem(lineItemId));
    }

    @Override
    public OrderOutputData createOrder(CreateOrderInputData input) {
        return toOutputData(repository.save(new Order(input.customerName())));
    }

    @Override
    public LineItemOutputData addLineItem(AddLineItemInputData input) {
        Order order = loadOrder(input.orderId());
        order.addItem(new LineItem(input.name(), input.unitPriceInCents(), input.quantity()));
        Order saved = repository.save(order);
        List<LineItem> items = saved.getItems();
        return toOutputData(items.get(items.size() - 1)); // the new item is always appended last
    }

    @Override
    public OrderOutputData removeLineItem(long orderId, long lineItemId) {
        Order order = loadOrder(orderId);
        order.removeItem(lineItemId);
        return toOutputData(repository.save(order));
    }

    @Override
    public void deleteOrder(long orderId) {
        loadOrder(orderId); // 404 if it does not exist
        repository.deleteById(orderId);
    }

    @Override
    public OrderOutputData purchaseOrder(PurchaseOrderInputData input) {
        Order order = loadOrder(input.orderId());
        order.purchase(); // payment method / delivery service / coupon: not evaluated yet
        return toOutputData(repository.save(order));
    }

    private Order loadOrder(long orderId) {
        return repository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private static LineItemOutputData toOutputData(LineItem item) {
        return new LineItemOutputData(item.getId(), item.getName(), item.getUnitPriceInCents(), item.getQuantity(),
                item.getTotalPriceInCents());
    }

    private static OrderOutputData toOutputData(Order order) {
        List<LineItemOutputData> items = new ArrayList<>();
        for (LineItem item : order.getItems()) {
            items.add(toOutputData(item));
        }
        return new OrderOutputData(order.getId(), order.getCustomerName(), order.getStatus().name(), items,
                order.getLumpSum(), order.getCheckoutAt());
    }
}
