CREATE TABLE promotions (

    id BIGSERIAL PRIMARY KEY,

    name VARCHAR(150) NOT NULL,

    description TEXT,

    code VARCHAR(50) UNIQUE,

    promotion_type VARCHAR(30) NOT NULL,

    discount_type VARCHAR(30) NOT NULL,

    discount_value NUMERIC(14, 2) NOT NULL,

    minimum_order_amount NUMERIC(14, 2)
        NOT NULL DEFAULT 0,

    maximum_discount_amount NUMERIC(14, 2),

    scope VARCHAR(30) NOT NULL DEFAULT 'ALL_PRODUCTS',

    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',

    starts_at TIMESTAMPTZ NOT NULL,

    ends_at TIMESTAMPTZ,

    total_usage_limit INTEGER,

    per_customer_usage_limit INTEGER,

    first_order_only BOOLEAN NOT NULL DEFAULT FALSE,

    priority INTEGER NOT NULL DEFAULT 0,

    created_by BIGINT REFERENCES users(id),

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_promotion_type
        CHECK (
            promotion_type IN ('COUPON', 'AUTOMATIC')
        ),

    CONSTRAINT chk_promotion_discount_type
        CHECK (
            discount_type IN ('PERCENTAGE', 'FIXED_AMOUNT')
        ),

    CONSTRAINT chk_promotion_discount_value
        CHECK (
            discount_value > 0
            AND (
                discount_type <> 'PERCENTAGE'
                OR discount_value <= 100
            )
        ),

    CONSTRAINT chk_promotion_minimum_amount
        CHECK (minimum_order_amount >= 0),

    CONSTRAINT chk_promotion_maximum_discount
        CHECK (
            maximum_discount_amount IS NULL
            OR maximum_discount_amount > 0
        ),

    CONSTRAINT chk_promotion_scope
        CHECK (
            scope IN (
                'ALL_PRODUCTS',
                'SELECTED_PRODUCTS',
                'SELECTED_CATEGORIES'
            )
        ),

    CONSTRAINT chk_promotion_status
        CHECK (
            status IN (
                'DRAFT',
                'ACTIVE',
                'INACTIVE',
                'ARCHIVED'
            )
        ),

    CONSTRAINT chk_promotion_dates
        CHECK (
            ends_at IS NULL
            OR ends_at > starts_at
        ),

    CONSTRAINT chk_promotion_total_limit
        CHECK (
            total_usage_limit IS NULL
            OR total_usage_limit > 0
        ),

    CONSTRAINT chk_promotion_customer_limit
        CHECK (
            per_customer_usage_limit IS NULL
            OR per_customer_usage_limit > 0
        ),

    CONSTRAINT chk_promotion_priority
        CHECK (priority >= 0),

    CONSTRAINT chk_promotion_code
        CHECK (
            (
                promotion_type = 'COUPON'
                AND code IS NOT NULL
                AND code ~ '^[A-Z0-9_-]{3,50}$'
            )
            OR
            (
                promotion_type = 'AUTOMATIC'
                AND code IS NULL
            )
        )
);


CREATE TABLE promotion_products (

    id BIGSERIAL PRIMARY KEY,

    promotion_id BIGINT NOT NULL
        REFERENCES promotions(id) ON DELETE CASCADE,

    product_id BIGINT NOT NULL
        REFERENCES products(id),

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_promotion_product
        UNIQUE (promotion_id, product_id)
);


CREATE TABLE promotion_categories (

    id BIGSERIAL PRIMARY KEY,

    promotion_id BIGINT NOT NULL
        REFERENCES promotions(id) ON DELETE CASCADE,

    category_id BIGINT NOT NULL
        REFERENCES categories(id),

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_promotion_category
        UNIQUE (promotion_id, category_id)
);


CREATE TABLE promotion_usages (

    id BIGSERIAL PRIMARY KEY,

    promotion_id BIGINT NOT NULL
        REFERENCES promotions(id),

    user_id BIGINT NOT NULL
        REFERENCES users(id),

    order_id BIGINT NOT NULL
        REFERENCES orders(id),

    promotion_name VARCHAR(150) NOT NULL,

    promotion_code VARCHAR(50),

    discount_amount NUMERIC(14, 2) NOT NULL,

    eligible_amount NUMERIC(14, 2) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'RESERVED',

    reserved_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    consumed_at TIMESTAMPTZ,

    released_at TIMESTAMPTZ,

    release_reason VARCHAR(500),

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_promotion_usage_order
        UNIQUE (order_id),

    CONSTRAINT chk_promotion_usage_amount
        CHECK (
            discount_amount > 0
            AND eligible_amount > 0
            AND discount_amount <= eligible_amount
        ),

    CONSTRAINT chk_promotion_usage_status
        CHECK (
            status IN (
                'RESERVED',
                'CONSUMED',
                'RELEASED'
            )
        )
);


CREATE INDEX idx_promotions_status_dates
    ON promotions(status, starts_at, ends_at);

CREATE INDEX idx_promotions_type_status
    ON promotions(promotion_type, status);

CREATE INDEX idx_promotions_priority
    ON promotions(priority DESC, id);

CREATE INDEX idx_promotion_products_product
    ON promotion_products(product_id);

CREATE INDEX idx_promotion_categories_category
    ON promotion_categories(category_id);

CREATE INDEX idx_promotion_usages_status
    ON promotion_usages(promotion_id, status);

CREATE INDEX idx_promotion_usages_customer
    ON promotion_usages(promotion_id, user_id, status);

CREATE INDEX idx_promotion_usages_user
    ON promotion_usages(user_id);