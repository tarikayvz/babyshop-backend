ALTER TABLE home_ready_images ADD COLUMN position integer NOT NULL DEFAULT 0 CHECK (position BETWEEN 0 AND 11);
ALTER TABLE home_ready_images DROP CONSTRAINT home_ready_images_pkey;
ALTER TABLE home_ready_images ADD PRIMARY KEY (slot, position);
