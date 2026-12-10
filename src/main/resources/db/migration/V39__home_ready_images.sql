CREATE TABLE home_ready_images (slot integer PRIMARY KEY CHECK (slot BETWEEN 1 AND 3), image_url varchar(500) NOT NULL, caption varchar(100) NOT NULL);
