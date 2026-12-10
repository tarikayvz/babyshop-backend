ALTER TABLE carts
ADD COLUMN coupon_code VARCHAR(50);

ALTER TABLE carts
ADD CONSTRAINT chk_cart_coupon_code
CHECK (
    coupon_code IS NULL
    OR coupon_code ~ '^[A-Z0-9_-]{3,50}$'
);