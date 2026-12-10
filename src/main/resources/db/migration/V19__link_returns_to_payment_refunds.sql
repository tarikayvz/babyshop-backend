ALTER TABLE return_requests
    ADD COLUMN refund_payment_id BIGINT,
    ADD COLUMN payment_refund_id BIGINT,
    ADD COLUMN refund_idempotency_key VARCHAR(100);

ALTER TABLE return_requests
    ADD CONSTRAINT fk_return_refund_payment
    FOREIGN KEY (refund_payment_id)
    REFERENCES payments(id)
    ON DELETE RESTRICT;

ALTER TABLE return_requests
    ADD CONSTRAINT fk_return_payment_refund
    FOREIGN KEY (payment_refund_id)
    REFERENCES payment_refunds(id)
    ON DELETE RESTRICT;

ALTER TABLE return_requests
    ADD CONSTRAINT uq_return_payment_refund
    UNIQUE (payment_refund_id);

ALTER TABLE return_requests
    ADD CONSTRAINT uq_return_refund_idempotency
    UNIQUE (refund_idempotency_key);

CREATE INDEX idx_returns_refund_payment
    ON return_requests(refund_payment_id);