INSERT INTO orders (id, customer_name, customer_email, status, total_amount, created_at, updated_at)
VALUES
    (1, 'Alice Johnson', 'alice.johnson@example.com', 'PENDING', 4498.00, TIMESTAMP '2026-05-08 09:00:00', TIMESTAMP '2026-05-08 09:00:00'),
    (2, 'Bob Smith', 'bob.smith@example.com', 'PROCESSING', 1599.00, TIMESTAMP '2026-05-08 09:15:00', TIMESTAMP '2026-05-08 09:20:00'),
    (3, 'Carol Davis', 'carol.davis@example.com', 'SHIPPED', 2799.00, TIMESTAMP '2026-05-08 09:30:00', TIMESTAMP '2026-05-08 10:00:00'),
    (4, 'Daniel Lee', 'daniel.lee@example.com', 'DELIVERED', 999.00, TIMESTAMP '2026-05-08 08:45:00', TIMESTAMP '2026-05-08 11:30:00'),
    (5, 'Eva Brown', 'eva.brown@example.com', 'CANCELLED', 1299.00, TIMESTAMP '2026-05-08 08:50:00', TIMESTAMP '2026-05-08 09:10:00');

INSERT INTO order_items (id, product_name, quantity, unit_price, order_id)
VALUES
    (1, 'Mechanical Keyboard', 1, 3499.00, 1),
    (2, 'Gaming Mouse Pad', 1, 999.00, 1),
    (3, 'Wireless Mouse', 2, 799.50, 2),
    (4, 'USB-C Hub', 1, 2799.00, 3),
    (5, 'Notebook Stand', 1, 999.00, 4),
    (6, 'Laptop Sleeve', 1, 1299.00, 5);

ALTER TABLE orders ALTER COLUMN id RESTART WITH 100;
ALTER TABLE order_items ALTER COLUMN id RESTART WITH 100;
