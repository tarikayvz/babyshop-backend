ALTER TABLE products ADD COLUMN cost_price numeric(14,2) CHECK (cost_price >= 0);
ALTER TABLE product_variants ADD COLUMN cost_price numeric(14,2) CHECK (cost_price >= 0);
ALTER TABLE order_items ADD COLUMN unit_cost numeric(14,2) CHECK (unit_cost >= 0);
ALTER TABLE order_items ADD COLUMN total_cost numeric(14,2) CHECK (total_cost >= 0);
ALTER TABLE order_item_components ADD COLUMN unit_cost numeric(14,2) CHECK (unit_cost >= 0);
ALTER TABLE order_item_components ADD COLUMN total_cost numeric(14,2) CHECK (total_cost >= 0);