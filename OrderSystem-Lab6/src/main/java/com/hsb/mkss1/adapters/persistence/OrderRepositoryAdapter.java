package com.hsb.mkss1.adapters.persistence;

import com.hsb.mkss1.entities.LineItem;
import com.hsb.mkss1.entities.Order;
import com.hsb.mkss1.entities.OrderNotFoundException;
import com.hsb.mkss1.entities.OrderRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * GATEWAY (ring 3): implements the domain's OrderRepository interface with Spring Data JPA.
 * Maps between the domain objects (Order, LineItem) and the JPA entities. Every method runs in a transaction,
 * so the lazy line items can be read while mapping.
 */
@Repository
@Transactional
public class OrderRepositoryAdapter implements OrderRepository {
    private final OrderJpaRepository jpa;

    public OrderRepositoryAdapter(OrderJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Order save(Order order) {
        OrderJpaEntity entity;
        if (order.getId() == null) {
            entity = OrderJpaEntity.createNew();
        } else {
            entity = jpa.findById(order.getId()).orElseThrow(() -> new OrderNotFoundException(order.getId()));
        }
        entity.setCustomerName(order.getCustomerName());
        entity.setStatus(order.getStatus());
        entity.setCheckoutAt(order.getCheckoutAt());
        syncLineItems(entity, order.getItems());
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(long id) {
        return jpa.findById(id).map(OrderRepositoryAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Order> findAll() {
        List<Order> result = new ArrayList<>();
        for (OrderJpaEntity entity : jpa.findAll(Sort.by("id"))) {
            result.add(toDomain(entity));
        }
        return result;
    }

    @Override
    public void deleteById(long id) {
        jpa.findById(id).ifPresent(jpa::delete); // cascades to the line items
    }

    @Override
    public void deleteAll() {
        jpa.deleteAll();
    }

    /** Makes the entity's line items equal to the domain's: remove vanished, update known, add new ones. */
    private static void syncLineItems(OrderJpaEntity entity, List<LineItem> items) {
        Set<Long> keptIds = new HashSet<>();
        for (LineItem item : items) {
            if (item.getId() != null) {
                keptIds.add(item.getId());
            }
        }
        entity.getLineItems().removeIf(existing -> !keptIds.contains(existing.getId())); // orphanRemoval deletes
        for (LineItem item : items) {
            LineItemJpaEntity target = null;
            if (item.getId() != null) {
                for (LineItemJpaEntity existing : entity.getLineItems()) {
                    if (item.getId().equals(existing.getId())) {
                        target = existing;
                        break;
                    }
                }
            }
            if (target == null) {
                target = LineItemJpaEntity.createFor(entity);
                entity.getLineItems().add(target);
            }
            target.setName(item.getName());
            target.setUnitPriceInCents(item.getUnitPriceInCents());
            target.setQuantity(item.getQuantity());
        }
    }

    private static Order toDomain(OrderJpaEntity entity) {
        List<LineItem> items = new ArrayList<>();
        for (LineItemJpaEntity item : entity.getLineItems()) {
            items.add(new LineItem(item.getId(), item.getName(), item.getUnitPriceInCents(), item.getQuantity()));
        }
        return Order.restore(entity.getId(), entity.getCustomerName(), entity.getStatus(), items,
                entity.getCheckoutAt());
    }
}
