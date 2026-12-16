package com.hsb.mkss1.adapters.persistence;

import com.hsb.mkss1.entities.LineItem;
import com.hsb.mkss1.entities.Order;
import com.hsb.mkss1.entities.OrderNotFoundException;
import com.hsb.mkss1.entities.OrderRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simple in-memory implementation of the OrderRepository (used by the CLI and by tests).
 * NOT a Spring bean: the REST application uses the JPA adapter (OrderRepositoryAdapter).
 */
public class InMemoryOrderRepository implements OrderRepository {
    private final Map<Long, Order> store = new ConcurrentSkipListMap<>();
    private final AtomicLong nextOrderId = new AtomicLong(1);
    private final AtomicLong nextLineItemId = new AtomicLong(1);

    @Override
    public synchronized Order save(Order order) {
        Long id = order.getId();
        if (id == null) {
            id = nextOrderId.getAndIncrement();
        } else if (!store.containsKey(id)) {
            throw new OrderNotFoundException(id);
        }
        List<LineItem> items = new ArrayList<>();
        for (LineItem item : order.getItems()) {
            items.add(item.getId() != null ? item
                    : new LineItem(nextLineItemId.getAndIncrement(), item.getName(), item.getUnitPriceInCents(),
                            item.getQuantity()));
        }
        Order stored = Order.restore(id, order.getCustomerName(), order.getStatus(), items, order.getCheckoutAt());
        store.put(id, stored);
        return copyOf(stored);
    }

    @Override
    public Optional<Order> findById(long id) {
        return Optional.ofNullable(store.get(id)).map(InMemoryOrderRepository::copyOf);
    }

    @Override
    public List<Order> findAll() {
        List<Order> result = new ArrayList<>();
        for (Order order : store.values()) {
            result.add(copyOf(order));
        }
        return result;
    }

    @Override
    public synchronized void deleteById(long id) {
        store.remove(id);
    }

    @Override
    public synchronized void deleteAll() {
        store.clear();
    }

    /** Callers get copies, so changes are only stored by save(). */
    private static Order copyOf(Order o) {
        return Order.restore(o.getId(), o.getCustomerName(), o.getStatus(), o.getItems(), o.getCheckoutAt());
    }
}
