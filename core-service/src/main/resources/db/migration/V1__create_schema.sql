-- =====================================================================
-- Inventory Core Service - schema
-- =====================================================================

CREATE TABLE products (
    id             BIGSERIAL      PRIMARY KEY,
    sku            VARCHAR(50)    NOT NULL,
    name           VARCHAR(200)   NOT NULL,
    description    VARCHAR(1000),
    selling_price  NUMERIC(12, 2) NOT NULL,
    active         BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT ck_products_price_positive CHECK (selling_price > 0)
);

CREATE TABLE inventory (
    id                  BIGSERIAL PRIMARY KEY,
    product_id          BIGINT    NOT NULL,
    available_quantity  INTEGER   NOT NULL,
    minimum_stock_level INTEGER   NOT NULL,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version             BIGINT    NOT NULL DEFAULT 0,
    CONSTRAINT uk_inventory_product UNIQUE (product_id),
    CONSTRAINT fk_inventory_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT ck_inventory_quantity_non_negative CHECK (available_quantity >= 0),
    CONSTRAINT ck_inventory_minimum_non_negative CHECK (minimum_stock_level >= 0)
);

CREATE TABLE suppliers (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(150) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_suppliers_name UNIQUE (name)
);

CREATE TABLE supplier_products (
    id                 BIGSERIAL      PRIMARY KEY,
    supplier_id        BIGINT         NOT NULL,
    product_id         BIGINT         NOT NULL,
    available_quantity INTEGER        NOT NULL,
    unit_cost          NUMERIC(12, 2) NOT NULL,
    delivery_days      INTEGER        NOT NULL,
    updated_at         TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_supplier_products_pair UNIQUE (supplier_id, product_id),
    CONSTRAINT fk_supplier_products_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id),
    CONSTRAINT fk_supplier_products_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT ck_supplier_products_quantity_non_negative CHECK (available_quantity >= 0),
    CONSTRAINT ck_supplier_products_cost_positive CHECK (unit_cost > 0),
    CONSTRAINT ck_supplier_products_delivery_positive CHECK (delivery_days > 0)
);
CREATE INDEX idx_supplier_products_product ON supplier_products (product_id);

CREATE TABLE sales (
    id             BIGSERIAL      PRIMARY KEY,
    sale_reference VARCHAR(100)   NOT NULL,
    product_id     BIGINT         NOT NULL,
    quantity       INTEGER        NOT NULL,
    unit_price     NUMERIC(12, 2) NOT NULL,
    total_amount   NUMERIC(14, 2) NOT NULL,
    created_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sales_sale_reference UNIQUE (sale_reference),
    CONSTRAINT fk_sales_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT ck_sales_quantity_positive CHECK (quantity > 0)
);
CREATE INDEX idx_sales_product_created ON sales (product_id, created_at);

CREATE TABLE purchase_requests (
    id                  BIGSERIAL      PRIMARY KEY,
    request_reference   VARCHAR(50)    NOT NULL,
    product_id          BIGINT         NOT NULL,
    supplier_id         BIGINT         NOT NULL,
    quantity            INTEGER        NOT NULL,
    unit_cost           NUMERIC(12, 2) NOT NULL,
    total_cost          NUMERIC(14, 2) NOT NULL,
    delivery_days       INTEGER        NOT NULL,
    status              VARCHAR(20)    NOT NULL,
    reason              VARCHAR(500)   NOT NULL,
    approved_by         VARCHAR(100),
    approval_note       VARCHAR(500),
    created_at          TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_at         TIMESTAMP,
    received_at         TIMESTAMP,
    cancelled_at        TIMESTAMP,
    cancellation_reason VARCHAR(500),
    updated_at          TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_purchase_requests_reference UNIQUE (request_reference),
    CONSTRAINT fk_purchase_requests_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_purchase_requests_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id),
    CONSTRAINT ck_purchase_requests_quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_purchase_requests_status CHECK (status IN ('DRAFT', 'SUBMITTED', 'RECEIVED', 'CANCELLED'))
);
CREATE INDEX idx_purchase_requests_product ON purchase_requests (product_id);

-- Only ONE open (DRAFT or SUBMITTED) purchase request may exist per product.
-- This is the last line of defence if two requests race each other.
CREATE UNIQUE INDEX uq_purchase_requests_open_product
    ON purchase_requests (product_id)
    WHERE status IN ('DRAFT', 'SUBMITTED');
