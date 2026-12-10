CREATE TABLE account_tokens (

    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    token_type VARCHAR(30) NOT NULL,

    token_hash VARCHAR(64) NOT NULL,

    expires_at TIMESTAMPTZ NOT NULL,

    used_at TIMESTAMPTZ,

    revoked_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_account_tokens_hash
        UNIQUE (token_hash),

    CONSTRAINT chk_account_token_type
        CHECK (
            token_type IN (
                'EMAIL_VERIFICATION',
                'PASSWORD_RESET'
            )
        ),

    CONSTRAINT chk_account_token_expiration
        CHECK (expires_at > created_at),

    CONSTRAINT chk_account_token_state
        CHECK (
            used_at IS NULL OR revoked_at IS NULL
        )
);

CREATE INDEX idx_account_tokens_user_type
    ON account_tokens(user_id, token_type);

CREATE INDEX idx_account_tokens_expiration
    ON account_tokens(expires_at);

CREATE UNIQUE INDEX uk_account_tokens_active
    ON account_tokens(user_id, token_type)
    WHERE used_at IS NULL
      AND revoked_at IS NULL;