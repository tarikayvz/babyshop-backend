-- Reporting and operational lookup indexes.
CREATE INDEX IF NOT EXISTS idx_bs_orders_recent ON orders (created_at DESC, id DESC);
CREATE INDEX IF NOT EXISTS idx_bs_orders_paid_report ON orders (paid_at, id) WHERE currency = 'TRY' AND paid_at IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_bs_payments_paid_report ON payments (paid_at, order_id) WHERE currency = 'TRY' AND paid_at IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_bs_refunds_completed_report ON payment_refunds (completed_at) WHERE status = 'SUCCEEDED' AND currency = 'TRY';
CREATE INDEX IF NOT EXISTS idx_bs_products_low_stock ON products (stock_quantity, id) WHERE status = 'ACTIVE' AND has_variants = false;
CREATE INDEX IF NOT EXISTS idx_bs_variants_low_stock ON product_variants (stock_quantity, product_id, id) WHERE active = true;
