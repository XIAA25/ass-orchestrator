-- Only players who have a secret achievement see what it is. The achievements that exist are not secret.
ALTER TABLE achievement_rule ADD COLUMN secret BOOLEAN NOT NULL DEFAULT false;
