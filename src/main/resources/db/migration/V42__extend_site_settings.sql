ALTER TABLE site_settings
 ADD COLUMN favicon_url VARCHAR(500),
 ADD COLUMN whatsapp_phone VARCHAR(40),
 ADD COLUMN store_address VARCHAR(500),
 ADD COLUMN announcement_text VARCHAR(250),
 ADD COLUMN announcement_enabled BOOLEAN NOT NULL DEFAULT FALSE,
 ADD COLUMN announcement_background VARCHAR(7) NOT NULL DEFAULT '#25483d',
 ADD COLUMN announcement_color VARCHAR(7) NOT NULL DEFAULT '#ffffff';
