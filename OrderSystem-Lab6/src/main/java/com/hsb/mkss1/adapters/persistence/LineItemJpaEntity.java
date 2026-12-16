package com.hsb.mkss1.adapters.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** JPA mapping of a line item (persistence detail, ring 3). */
@Entity
@Table(name = "line_items")
public class LineItemJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderJpaEntity order;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "unit_price_in_cents", nullable = false)
    private int unitPriceInCents;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    protected LineItemJpaEntity() {
        // required by JPA
    }

    static LineItemJpaEntity createFor(OrderJpaEntity order) {
        LineItemJpaEntity item = new LineItemJpaEntity();
        item.order = order;
        return item;
    }

    public Long getId() { return id; }
    public OrderJpaEntity getOrder() { return order; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getUnitPriceInCents() { return unitPriceInCents; }
    public void setUnitPriceInCents(int unitPriceInCents) { this.unitPriceInCents = unitPriceInCents; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
