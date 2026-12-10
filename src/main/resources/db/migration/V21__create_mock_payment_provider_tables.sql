CREATE TABLE mock_payment_sessions (

    payment_number VARCHAR(100) PRIMARY KEY,

    provider_payment_id VARCHAR(255) NOT NULL UNIQUE,

    session_id VARCHAR(255) NOT NULL UNIQUE,

    amount NUMERIC(14, 2) NOT NULL,

    currency VARCHAR(3) NOT NULL,

    status VARCHAR(30) NOT NULL,

    refunded_amount NUMERIC(14, 2)
        NOT NULL DEFAULT 0,

    expires_at TIMESTAMPTZ NOT NULL,

    paid_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_mock_payment_amount
        CHECK (amount > 0),

    CONSTRAINT chk_mock_payment_refunded_amount
        CHECK (
            refunded_amount >= 0
            AND refunded_amount <= amount
        ),

    CONSTRAINT chk_mock_payment_currency
        CHECK (currency = 'TRY'),

    CONSTRAINT chk_mock_payment_status
        CHECK (
            status IN (
                'PENDING',
                'SUCCEEDED',
                'FAILED',
                'EXPIRED'
            )
        ),

    CONSTRAINT chk_mock_payment_paid_at
        CHECK (
            status <> 'SUCCEEDED'
            OR paid_at IS NOT NULL
        )
);


CREATE TABLE mock_payment_refunds (

    refund_number VARCHAR(100) PRIMARY KEY,

    payment_number VARCHAR(100) NOT NULL,

    provider_refund_id VARCHAR(255)
        NOT NULL UNIQUE,

    amount NUMERIC(14, 2) NOT NULL,

    currency VARCHAR(3) NOT NULL,

    reason VARCHAR(500) NOT NULL,

    completed_at TIMESTAMPTZ NOT NULL,

    created_at TIMESTAMPTZ
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_mock_refund_payment
        FOREIGN KEY (payment_number)
        REFERENCES mock_payment_sessions(payment_number),

    CONSTRAINT chk_mock_refund_amount
        CHECK (amount > 0),

    CONSTRAINT chk_mock_refund_currency
        CHECK (currency = 'TRY')
);


CREATE INDEX idx_mock_payment_status_expiration
    ON mock_payment_sessions(status, expires_at);


CREATE INDEX idx_mock_refunds_payment_number
    ON mock_payment_refunds(payment_number);