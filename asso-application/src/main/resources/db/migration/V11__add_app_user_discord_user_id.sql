-- The player's own Discord user id, for direct messages from the bot; NULL means no messages. A numeric id kept as
-- text: it is only ever passed on. Not unique: nothing goes wrong when two accounts share a Discord user.
ALTER TABLE app_user ADD COLUMN discord_user_id VARCHAR(25);
