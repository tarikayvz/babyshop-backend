CREATE TABLE site_pages (id BIGSERIAL PRIMARY KEY, slug VARCHAR(120) NOT NULL UNIQUE, title VARCHAR(150) NOT NULL, content TEXT NOT NULL, sort_order INTEGER NOT NULL DEFAULT 0 CHECK(sort_order>=0), active BOOLEAN NOT NULL DEFAULT FALSE, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW());
CREATE INDEX idx_site_pages_public ON site_pages(active,sort_order,id);
CREATE TABLE site_faqs (id BIGSERIAL PRIMARY KEY, question VARCHAR(300) NOT NULL, answer TEXT NOT NULL, sort_order INTEGER NOT NULL DEFAULT 0 CHECK(sort_order>=0), active BOOLEAN NOT NULL DEFAULT FALSE, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW());
CREATE INDEX idx_site_faqs_public ON site_faqs(active,sort_order,id);
CREATE TABLE site_social_links (id BIGSERIAL PRIMARY KEY, platform VARCHAR(50) NOT NULL UNIQUE, url VARCHAR(500) NOT NULL, sort_order INTEGER NOT NULL DEFAULT 0 CHECK(sort_order>=0), active BOOLEAN NOT NULL DEFAULT FALSE, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW());
CREATE INDEX idx_site_social_links_public ON site_social_links(active,sort_order,id);
