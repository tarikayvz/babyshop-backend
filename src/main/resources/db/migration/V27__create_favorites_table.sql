CREATE TABLE favorites (
    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    product_id BIGINT NOT NULL
        REFERENCES products(id) ON DELETE CASCADE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_favorites_user_product
        UNIQUE (user_id, product_id)
);

CREATE INDEX idx_favorites_user_created
    ON favorites(user_id, created_at DESC, id DESC);

CREATE INDEX idx_favorites_product
    ON favorites(product_id);