package com.hsb.mkss1.adapters.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hsb.mkss1.entities.LineItem;
import com.hsb.mkss1.entities.Order;
import com.hsb.mkss1.entities.OrderNotFoundException;
import com.hsb.mkss1.entities.OrderRepository;
import com.hsb.mkss1.entities.OrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.context.annotation.Import;

/**
 * Subtask 1: orders and line items can be persisted and read back with intact associations.
 * Runs against the embedded H2 database with schema.sql + data.sql (each test is rolled back).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Import(OrderRepositoryAdapter.class)
class OrderRepositoryAdapterTests {

    @Autowired
    private OrderRepository repository;

    @Test
    void sampleDataIsLoadedWithAssociations() {
        assertThat(repository.findAll()).hasSize(3);
        Order alice = repository.findById(1).orElseThrow();
        assertThat(alice.getCustomerName()).isEqualTo("Alice Example");
        assertThat(alice.getStatus()).isEqualTo(OrderStatus.IN_PREPARATION);
        assertThat(alice.getItems()).hasSize(2);
        assertThat(alice.getItems().get(0).getName()).isEqualTo("Espresso machine");
        assertThat(repository.findById(2).orElseThrow().getStatus()).isEqualTo(OrderStatus.COMMITTED);
        assertThat(repository.findById(2).orElseThrow().getCheckoutAt()).isNotNull();
        assertThat(repository.findById(3).orElseThrow().getItems()).isEmpty();
    }

    @Test
    void savedOrderGetsIdsAndCanBeReadBack() {
        Order order = new Order("Dora");
        order.addItem(new LineItem("Pen", 150, 2));
        order.addItem(new LineItem("Book", 500, 1));

        Order saved = repository.save(order);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getItems()).allSatisfy(item -> assertThat(item.getId()).isNotNull());
        Order loaded = repository.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getCustomerName()).isEqualTo("Dora");
        assertThat(loaded.getStatus()).isEqualTo(OrderStatus.IN_PREPARATION);
        assertThat(loaded.getItems()).extracting(LineItem::getName).containsExactly("Pen", "Book");
        assertThat(loaded.getLumpSum()).isEqualTo(800);
    }

    @Test
    void updateAddsAndRemovesLineItems() {
        Order order = repository.findById(1).orElseThrow();
        long firstItemId = order.getItems().get(0).getId();
        order.removeItem(firstItemId);
        order.addItem(new LineItem("New product", 100, 1));

        Order saved = repository.save(order);

        assertThat(saved.getItems()).hasSize(2);
        assertThat(saved.getItems()).extracting(LineItem::getName).containsExactly("Coffee beans 1kg", "New product");
        assertThat(repository.findById(1).orElseThrow().getItems()).hasSize(2);
    }

    @Test
    void purchasePersistsStatusAndCheckoutDate() {
        Order order = repository.findById(1).orElseThrow();
        order.purchase();
        repository.save(order);

        Order loaded = repository.findById(1).orElseThrow();
        assertThat(loaded.getStatus()).isEqualTo(OrderStatus.COMMITTED);
        assertThat(loaded.getCheckoutAt()).isNotNull();
    }

    @Test
    void deleteRemovesOrderWithItsLineItems() {
        repository.deleteById(1);
        assertThat(repository.findById(1)).isEmpty();
        assertThat(repository.findAll()).hasSize(2);
        repository.deleteById(1); // deleting a missing order is a no-op
    }

    @Test
    void savingUnknownOrderFails() {
        Order unknown = Order.restore(9999L, "Ghost", OrderStatus.EMPTY, java.util.List.of(), null);
        assertThatThrownBy(() -> repository.save(unknown)).isInstanceOf(OrderNotFoundException.class);
    }
}
