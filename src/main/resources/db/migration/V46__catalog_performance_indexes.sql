-- ==========================================
-- PRODUCT LISTING INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_bs_products_status_created
    ON products(status, created_at DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_bs_products_category_status_created
    ON products(category_id, status, created_at DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_bs_products_featured_created
    ON products(status, featured, created_at DESC, id DESC);

-- ==========================================
-- PRODUCT IMAGE INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_bs_product_images_sorted
    ON product_images(product_id, sort_order, id);

-- ==========================================
-- GIFT BOX INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_bs_gift_boxes_status_created
    ON gift_boxes(status, created_at DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_bs_gift_box_items_sorted
    ON gift_box_items(gift_box_id, sort_order, id);

CREATE INDEX IF NOT EXISTS idx_bs_gift_box_images_sorted
    ON gift_box_images(gift_box_id, sort_order, id);

-- ==========================================
-- CUSTOMER ORDER INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_bs_orders_user_status_created
    ON orders(user_id, status, created_at DESC, id DESC);

