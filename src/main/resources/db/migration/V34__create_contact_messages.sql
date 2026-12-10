CREATE TABLE contact_messages (
 id BIGSERIAL PRIMARY KEY, name VARCHAR(120) NOT NULL, email VARCHAR(254) NOT NULL,
 subject VARCHAR(150) NOT NULL, message VARCHAR(5000) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'NEW' CHECK(status IN ('NEW','READ','RESOLVED')),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_contact_status ON contact_messages(status,id DESC);
