CREATE TABLE site_banners (
 id BIGSERIAL PRIMARY KEY,
 title VARCHAR(150) NOT NULL,
 description VARCHAR(500),
 image_url VARCHAR(500) NOT NULL,
 mobile_image_url VARCHAR(500),
 button_text VARCHAR(80),
 target_url VARCHAR(500),
 sort_order INTEGER NOT NULL DEFAULT 0 CHECK (sort_order >= 0),
 active BOOLEAN NOT NULL DEFAULT FALSE,
 starts_at TIMESTAMPTZ,
 ends_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
 updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
 CHECK (starts_at IS NULL OR ends_at IS NULL OR ends_at > starts_at),
 CHECK ((button_text IS NULL) = (target_url IS NULL))
);
CREATE INDEX idx_site_banners_display ON site_banners(active, sort_order, id);
