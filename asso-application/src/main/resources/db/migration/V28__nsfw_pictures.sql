-- Whether the search for pictures of a new item may suggest explicit ones.
ALTER TABLE gacha_settings ADD COLUMN nsfw_pictures_allowed BOOLEAN NOT NULL DEFAULT FALSE;
