-- When the player closed the notice about this unlock; empty while they have not. Unlocks from before there was a notice
-- count as seen.
ALTER TABLE achievement_unlock ADD COLUMN seen_at TIMESTAMPTZ;
UPDATE achievement_unlock SET seen_at = now();
