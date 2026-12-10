ALTER TABLE order_items
DROP CONSTRAINT chk_order_items_total;

ALTER TABLE order_items
ADD CONSTRAINT chk_order_items_total
CHECK (
    total_price = (
        unit_price * quantity
        - promotion_discount_amount
    )
    AND
    total_price = (
        original_unit_price * quantity
        - discount_amount
        + packaging_fee
    )
);