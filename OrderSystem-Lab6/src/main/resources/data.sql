-- Sample data for testing the REST API (ids are generated: orders 1..3, line items 1..3)
INSERT INTO orders (customer_name, status, checkout_at) VALUES ('Alice Example', 'IN_PREPARATION', NULL);
INSERT INTO orders (customer_name, status, checkout_at) VALUES ('Bob Beispiel', 'COMMITTED', '2026-12-01 10:15:00');
INSERT INTO orders (customer_name, status, checkout_at) VALUES ('Carla Muster', 'EMPTY', NULL);

INSERT INTO line_items (order_id, name, unit_price_in_cents, quantity) VALUES (1, 'Espresso machine', 14999, 1);
INSERT INTO line_items (order_id, name, unit_price_in_cents, quantity) VALUES (1, 'Coffee beans 1kg', 1899, 2);
INSERT INTO line_items (order_id, name, unit_price_in_cents, quantity) VALUES (2, 'USB-C cable', 999, 3);
