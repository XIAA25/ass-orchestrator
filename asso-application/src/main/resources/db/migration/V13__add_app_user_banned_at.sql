-- When an admin banned the player; NULL for everyone else. The account and its plays stay, so a ban can be lifted.
ALTER TABLE app_user ADD COLUMN banned_at TIMESTAMPTZ;
