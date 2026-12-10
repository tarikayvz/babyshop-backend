CREATE TABLE support_tickets (
 id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
 order_id BIGINT REFERENCES orders(id), assigned_admin_id BIGINT REFERENCES users(id),
 subject VARCHAR(150) NOT NULL, category VARCHAR(30) NOT NULL, priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
 status VARCHAR(30) NOT NULL DEFAULT 'OPEN', created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 CONSTRAINT chk_support_status CHECK (status IN ('OPEN','IN_PROGRESS','WAITING_CUSTOMER','RESOLVED','CLOSED')),
 CONSTRAINT chk_support_priority CHECK (priority IN ('LOW','NORMAL','HIGH','URGENT')),
 CONSTRAINT chk_support_category CHECK (category IN ('ORDER','PAYMENT','SHIPPING','RETURN','PRODUCT','ACCOUNT','OTHER'))
);
CREATE INDEX idx_support_user ON support_tickets(user_id,created_at DESC);
CREATE INDEX idx_support_status ON support_tickets(status,updated_at DESC);
CREATE TABLE support_messages (
 id BIGSERIAL PRIMARY KEY, ticket_id BIGINT NOT NULL REFERENCES support_tickets(id), sender_id BIGINT NOT NULL REFERENCES users(id),
 sender_type VARCHAR(20) NOT NULL CHECK (sender_type IN ('CUSTOMER','ADMIN')), message VARCHAR(5000) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_support_messages_ticket ON support_messages(ticket_id,id);
CREATE TABLE support_ticket_histories (
 id BIGSERIAL PRIMARY KEY, ticket_id BIGINT NOT NULL REFERENCES support_tickets(id), changed_by BIGINT NOT NULL REFERENCES users(id),
 previous_status VARCHAR(30), new_status VARCHAR(30) NOT NULL, reason VARCHAR(500), created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_support_history_ticket ON support_ticket_histories(ticket_id,id);
