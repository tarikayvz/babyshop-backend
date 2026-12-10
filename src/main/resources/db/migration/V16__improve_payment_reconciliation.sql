DROP INDEX uq_payments_active_order;

CREATE UNIQUE INDEX uq_payments_active_order
    ON payments(order_id)
    WHERE status IN (
        'PENDING',
        'PROCESSING'
    );

CREATE INDEX idx_payments_reconciliation
    ON payments(status, updated_at, id);

CREATE INDEX idx_webhooks_reconciliation
    ON payment_webhook_events(status, updated_at, id);

CREATE INDEX idx_refunds_reconciliation
    ON payment_refunds(status, updated_at, id);