-- Three dishes do not have a suitable free photo yet. Clear their image link so the page uses the
-- placeholder art straight away (instead of requesting a file that does not exist).
-- To add a photo later: put the file in frontend/public/dishes/ and run
--   UPDATE menu_items SET image_url = '/dishes/<slug>.jpg' WHERE name = '<dish>';
-- in a NEW migration (never edit one that has already run).
UPDATE menu_items SET image_url = NULL WHERE name IN ('Garlic Bread', 'Mushroom Risotto', 'Sparkling Water');
