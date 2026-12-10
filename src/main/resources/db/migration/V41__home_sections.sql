CREATE TABLE home_sections (section_key VARCHAR(40) PRIMARY KEY, sort_order INTEGER NOT NULL, visible BOOLEAN NOT NULL DEFAULT TRUE);
INSERT INTO home_sections(section_key,sort_order) VALUES
('hero',0),
('perks',1),
('categories',2),
('giftShowcase',3),
('featured',4),
('newest',5),
('discounted',6),
('extras',7);
