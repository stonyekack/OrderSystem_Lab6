package com.hsb.mkss1.entities;

import java.util.List;
import java.util.Optional;

/**
 * REPOSITORY INTERFACE: the use cases depend on this abstraction, the implementation (JPA / in-memory)
 * lives in the outer ring (adapters.persistence) -> Dependency Inversion.
 */
public interface OrderRepository {

    /**
     * Stores a new order (id == null) or updates an existing one, including its line items.
     * Returns the stored state with all generated ids (order and line items).
     * @throws OrderNotFoundException if the order has an id that is not stored
     */
    Order save(Order order);

    Optional<Order> findById(long id);

    /** All orders, ordered by id. */
    List<Order> findAll();

    /** Deletes the order including its line items; does nothing if it does not exist. */
    void deleteById(long id);

    void deleteAll();
}
