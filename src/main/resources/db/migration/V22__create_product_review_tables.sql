-- ==========================================
-- PRODUCT REVIEWS
-- ==========================================

CREATE TABLE product_reviews (

    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,

    rating INTEGER NOT NULL,

    title VARCHAR(150),
    comment TEXT,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    rejection_reason VARCHAR(500),

    moderated_by BIGINT,
    moderated_at TIMESTAMPTZ,

    published_at TIMESTAMPTZ,
    deleted_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_product_review_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT fk_product_review_product
        FOREIGN KEY (product_id)
        REFERENCES products(id),

    CONSTRAINT fk_product_review_moderator
        FOREIGN KEY (moderated_by)
        REFERENCES users(id),

    CONSTRAINT uq_product_review_user_product
        UNIQUE (user_id, product_id),

    CONSTRAINT chk_product_review_rating
        CHECK (rating BETWEEN 1 AND 5),

    CONSTRAINT chk_product_review_status
        CHECK (
            status IN (
                'PENDING',
                'APPROVED',
                'REJECTED',
                'HIDDEN',
                'DELETED'
            )
        ),

    CONSTRAINT chk_product_review_comment
        CHECK (
            comment IS NULL
            OR CHAR_LENGTH(comment) <= 3000
        )
);


-- ==========================================
-- REVIEW IMAGES
-- ==========================================

CREATE TABLE review_images (

    id BIGSERIAL PRIMARY KEY,

    review_id BIGINT NOT NULL,

    image_url VARCHAR(500) NOT NULL,
    alt_text VARCHAR(255),

    sort_order INTEGER NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_review_image_review
        FOREIGN KEY (review_id)
        REFERENCES product_reviews(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_review_image_sort_order
        CHECK (sort_order >= 0),

    CONSTRAINT uq_review_image_url
        UNIQUE (review_id, image_url)
);


-- ==========================================
-- REVIEW VOTES
-- ==========================================

CREATE TABLE review_votes (

    id BIGSERIAL PRIMARY KEY,

    review_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,

    helpful BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_review_vote_review
        FOREIGN KEY (review_id)
        REFERENCES product_reviews(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_review_vote_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT uq_review_vote_user
        UNIQUE (review_id, user_id)
);


-- ==========================================
-- REVIEW REPLIES
-- ==========================================

CREATE TABLE review_replies (

    id BIGSERIAL PRIMARY KEY,

    review_id BIGINT NOT NULL,
    admin_id BIGINT NOT NULL,

    message TEXT NOT NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_review_reply_review
        FOREIGN KEY (review_id)
        REFERENCES product_reviews(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_review_reply_admin
        FOREIGN KEY (admin_id)
        REFERENCES users(id),

    CONSTRAINT uq_review_reply_review
        UNIQUE (review_id),

    CONSTRAINT chk_review_reply_message
        CHECK (
            CHAR_LENGTH(TRIM(message))
            BETWEEN 1 AND 2000
        )
);


-- ==========================================
-- INDEXES
-- ==========================================

CREATE INDEX idx_reviews_product_status
    ON product_reviews(product_id, status);

CREATE INDEX idx_reviews_product_rating
    ON product_reviews(product_id, status, rating);

CREATE INDEX idx_reviews_product_published
    ON product_reviews(
        product_id,
        published_at DESC,
        id DESC
    )
    WHERE status = 'APPROVED';

CREATE INDEX idx_reviews_user_created
    ON product_reviews(
        user_id,
        created_at DESC,
        id DESC
    );

CREATE INDEX idx_reviews_status_created
    ON product_reviews(
        status,
        created_at DESC
    );

CREATE INDEX idx_review_images_order
    ON review_images(
        review_id,
        sort_order,
        id
    );

CREATE INDEX idx_review_votes_helpful
    ON review_votes(review_id, helpful);

CREATE INDEX idx_review_votes_user
    ON review_votes(user_id);

CREATE INDEX idx_review_replies_admin
    ON review_replies(admin_id);