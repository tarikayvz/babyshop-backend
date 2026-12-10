CREATE TABLE mail_outbox (

    id BIGSERIAL PRIMARY KEY,

    recipient VARCHAR(255) NOT NULL,

    subject VARCHAR(200) NOT NULL,

    content TEXT NOT NULL,

    event_key VARCHAR(150) NOT NULL UNIQUE,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    attempt_count INTEGER NOT NULL DEFAULT 0,

    max_attempts INTEGER NOT NULL DEFAULT 5,

    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    processing_started_at TIMESTAMPTZ,

    processing_token VARCHAR(36),

    sent_at TIMESTAMPTZ,

    last_error VARCHAR(500),

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_mail_outbox_status
        CHECK (
            status IN (
                'PENDING',
                'PROCESSING',
                'RETRY',
                'SENT',
                'FAILED'
            )
        ),

    CONSTRAINT chk_mail_outbox_attempts
        CHECK (
            attempt_count >= 0
            AND max_attempts > 0
        )
);

CREATE INDEX idx_mail_outbox_pending
    ON mail_outbox(next_attempt_at, id)
    WHERE status IN ('PENDING', 'RETRY');

CREATE INDEX idx_mail_outbox_processing
    ON mail_outbox(processing_started_at)
    WHERE status = 'PROCESSING';

CREATE INDEX idx_mail_outbox_created
    ON mail_outbox(created_at);