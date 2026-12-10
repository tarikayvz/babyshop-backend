ALTER TABLE orders
ADD COLUMN promotion_discount_amount NUMERIC(14,2)
NOT NULL DEFAULT 0;

ALTER TABLE orders
ADD COLUMN promotion_name VARCHAR(150);

ALTER TABLE orders
ADD COLUMN promotion_code VARCHAR(50);

ALTER TABLE order_items
ADD COLUMN promotion_discount_amount NUMERIC(14,2)
NOT NULL DEFAULT 0;

ALTER TABLE orders
ADD CONSTRAINT chk_order_promotion_discount
CHECK (
    promotion_discount_amount >= 0
    AND promotion_discount_amount <= discount_amount
);

ALTER TABLE order_items
ADD CONSTRAINT chk_order_item_promotion_discount
CHECK (
    promotion_discount_amount >= 0
    AND promotion_discount_amount <= discount_amount
);