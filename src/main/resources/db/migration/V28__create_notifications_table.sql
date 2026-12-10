CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    type VARCHAR(40) NOT NULL,

    title VARCHAR(150) NOT NULL,

    message VARCHAR(1000) NOT NULL,

    reference_id BIGINT,

    event_key VARCHAR(150) NOT NULL,

    is_read BOOLEAN NOT NULL DEFAULT FALSE,

    read_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_notification_user_event
        UNIQUE (user_id, event_key),

    CONSTRAINT chk_notification_read
        CHECK (
            (is_read = FALSE AND read_at IS NULL)
            OR
            (is_read = TRUE AND read_at IS NOT NULL)
        )
);

CREATE INDEX idx_notifications_user_created
    ON notifications(user_id, created_at DESC, id DESC);

CREATE INDEX idx_notifications_unread
    ON notifications(user_id)
    WHERE is_read = FALSE;