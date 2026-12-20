-- =====================================================================
-- Seed data
-- =====================================================================

INSERT INTO products (id, sku, name, description, selling_price, active) VALUES
 (1, 'KB001', 'Keyboard', 'Mechanical USB keyboard',      1500.00, TRUE),
 (2, 'MS001', 'Mouse',    'Wireless optical mouse',        800.00, TRUE),
 (3, 'MN001', 'Monitor',  '24 inch Full HD monitor',     12000.00, TRUE),
 (4, 'WC001', 'Webcam',   '1080p USB webcam',             2500.00, TRUE),
 (5, 'HS001', 'Headset',  'Over-ear headset with mic',    1800.00, TRUE);

INSERT INTO inventory (product_id, available_quantity, minimum_stock_level) VALUES
 (1, 40, 20),
 (2, 80, 25),
 (3,  5, 10),
 (4, 35, 15),
 (5, 12, 20);

INSERT INTO suppliers (id, name, active) VALUES
 (1, 'Supplier A', TRUE),
 (2, 'Supplier B', TRUE),
 (3, 'Supplier C', TRUE),
 (4, 'Supplier D', TRUE);

-- Supplier availability shown here is the CURRENT availability, i.e. after the
-- quantity reserved by the seeded SUBMITTED request (Supplier C / Monitor: 50 - 20 = 30).
INSERT INTO supplier_products (supplier_id, product_id, available_quantity, unit_cost, delivery_days) VALUES
 (1, 1, 100, 1000.00, 3),   -- A  Keyboard
 (2, 1, 200,  950.00, 7),   -- B  Keyboard
 (1, 2, 150,  450.00, 3),   -- A  Mouse
 (3, 3,  30, 9000.00, 5),   -- C  Monitor
 (4, 4,  60, 1700.00, 4),   -- D  Webcam
 (1, 5,  50, 1200.00, 3),   -- A  Headset
 (4, 5, 100, 1150.00, 6);   -- D  Headset

-- ---------------------------------------------------------------------
-- Sales history: about 3 weeks of daily sales per product over the last
-- 29 days (some days skipped). Stock levels above are already "current",
-- so these rows do not change inventory.
-- ---------------------------------------------------------------------
INSERT INTO sales (sale_reference, product_id, quantity, unit_price, total_amount, created_at)
SELECT
    'SEED-P' || p.id || '-D' || d.day,
    p.id,
    q.qty,
    p.selling_price,
    p.selling_price * q.qty,
    LOCALTIMESTAMP - make_interval(days => d.day::int) - make_interval(mins => ((p.id * 37 + d.day * 11) % 480)::int)
FROM products p
JOIN (VALUES (1, 2, 5), (2, 3, 6), (3, 1, 3), (4, 1, 4), (5, 1, 4)) AS prm(product_id, base_qty, spread)
  ON prm.product_id = p.id
CROSS JOIN generate_series(1, 29) AS d(day)
CROSS JOIN LATERAL (SELECT prm.base_qty + ((d.day * 7 + p.id * 3) % prm.spread) AS qty) AS q
WHERE (d.day + p.id) % 4 <> 0;

-- ---------------------------------------------------------------------
-- Purchase requests (one open request per product at most)
-- ---------------------------------------------------------------------
INSERT INTO purchase_requests
    (id, request_reference, product_id, supplier_id, quantity, unit_cost, total_cost, delivery_days,
     status, reason, approved_by, approval_note, created_at, approved_at, received_at, cancelled_at,
     cancellation_reason, updated_at)
VALUES
 -- DRAFT: Headset from Supplier D, awaiting manager approval
 (1, 'PR-SEED-0001', 5, 4, 50, 1150.00, 57500.00, 6,
  'DRAFT', 'Headset stock (12) is below the minimum level (20)',
  NULL, NULL, LOCALTIMESTAMP - INTERVAL '3 hours', NULL, NULL, NULL, NULL, LOCALTIMESTAMP - INTERVAL '3 hours'),

 -- SUBMITTED: Monitor from Supplier C, approved and waiting for delivery
 (2, 'PR-SEED-0002', 3, 3, 20, 9000.00, 180000.00, 5,
  'SUBMITTED', 'Monitor stock (5) is below the minimum level (10)',
  'manager.demo', 'Approved for urgent replenishment',
  LOCALTIMESTAMP - INTERVAL '2 days', LOCALTIMESTAMP - INTERVAL '1 day 20 hours', NULL, NULL, NULL,
  LOCALTIMESTAMP - INTERVAL '1 day 20 hours'),

 -- RECEIVED: Keyboards from Supplier B, already added to warehouse stock
 (3, 'PR-SEED-0003', 1, 2, 100, 950.00, 95000.00, 7,
  'RECEIVED', 'Regular keyboard replenishment',
  'manager.demo', 'Approved',
  LOCALTIMESTAMP - INTERVAL '20 days', LOCALTIMESTAMP - INTERVAL '19 days', LOCALTIMESTAMP - INTERVAL '12 days', NULL, NULL,
  LOCALTIMESTAMP - INTERVAL '12 days'),

 -- CANCELLED: Webcams from Supplier D, cancelled while still a draft
 (4, 'PR-SEED-0004', 4, 4, 30, 1700.00, 51000.00, 4,
  'CANCELLED', 'Webcam promotion stock',
  NULL, NULL,
  LOCALTIMESTAMP - INTERVAL '9 days', NULL, NULL, LOCALTIMESTAMP - INTERVAL '8 days',
  'Promotion was cancelled', LOCALTIMESTAMP - INTERVAL '8 days');

-- Move the sequences past the explicitly inserted ids
SELECT setval(pg_get_serial_sequence('products', 'id'),          (SELECT MAX(id) FROM products));
SELECT setval(pg_get_serial_sequence('suppliers', 'id'),         (SELECT MAX(id) FROM suppliers));
SELECT setval(pg_get_serial_sequence('purchase_requests', 'id'), (SELECT MAX(id) FROM purchase_requests));
