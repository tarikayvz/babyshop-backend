CREATE TABLE site_campaign_band (
 id integer PRIMARY KEY CHECK (id=1),
 headline varchar(150), eyebrow varchar(100), description varchar(250),
 left_image varchar(500), right_image varchar(500),
 button_text varchar(80), target_url varchar(500),
 height integer NOT NULL DEFAULT 140 CHECK (height BETWEEN 60 AND 240),
 animation varchar(12) NOT NULL DEFAULT 'pulse' CHECK (animation IN ('none','pulse','blink','slide')),
 animate_images boolean NOT NULL DEFAULT true,
 mobile boolean NOT NULL DEFAULT true,
 enabled boolean NOT NULL DEFAULT false,
 background varchar(7) NOT NULL DEFAULT '#f5d8ce',
 color varchar(7) NOT NULL DEFAULT '#783d43',
 starts_at timestamptz, ends_at timestamptz,
 CHECK (starts_at IS NULL OR ends_at IS NULL OR ends_at > starts_at)
);
INSERT INTO site_campaign_band(id) VALUES (1);
