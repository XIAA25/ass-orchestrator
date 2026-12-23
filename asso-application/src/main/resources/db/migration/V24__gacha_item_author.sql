-- Who created the item from a creation. Null for one the admin added.
ALTER TABLE gacha_item ADD COLUMN author_id BIGINT;
ALTER TABLE gacha_item
    ADD CONSTRAINT fk_gacha_item_author FOREIGN KEY (author_id) REFERENCES app_user (id) ON DELETE NO ACTION;
CREATE INDEX ix_gacha_item_author_id ON gacha_item (author_id);
