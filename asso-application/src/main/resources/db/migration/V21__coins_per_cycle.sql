-- What a counted cycle pays a player who takes part in the meta-game: the activity's own amount, or without one the
-- default from the settings.
ALTER TABLE queue_activity ADD COLUMN coins_per_cycle INTEGER;
ALTER TABLE queue_settings ADD COLUMN coins_per_cycle INTEGER NOT NULL DEFAULT 100;
