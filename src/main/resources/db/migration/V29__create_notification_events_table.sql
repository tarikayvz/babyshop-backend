CREATE TABLE notification_events (

    user_id BIGINT NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    event_key VARCHAR(150) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    PRIMARY KEY (user_id, event_key)
);

INSERT INTO notification_events (
    user_id,
    event_key,
    created_at
)
SELECT
    user_id,
    event_key,
    created_at
FROM notifications
ON CONFLICT DO NOTHING;