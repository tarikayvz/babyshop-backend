CREATE TABLE site_settings (
 id BIGINT PRIMARY KEY CHECK (id = 1),
 site_name VARCHAR(120) NOT NULL,
 slogan VARCHAR(250), logo_url VARCHAR(500),
 contact_email VARCHAR(254), contact_phone VARCHAR(40),
 seo_title VARCHAR(160), seo_description VARCHAR(320),
 maintenance_mode BOOLEAN NOT NULL DEFAULT FALSE,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
INSERT INTO site_settings(id,site_name) VALUES (1,'Babyshop');
