-- A second brand colour, for information accents (catch-ups, the player's place, links). The default is the
-- dashboard's indigo; existing installations get it too.
ALTER TABLE branding ADD COLUMN secondary_color VARCHAR(7) NOT NULL DEFAULT '#5b4bff';
