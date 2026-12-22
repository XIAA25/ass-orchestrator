-- The code an admin gives a player who forgot their password: at most one per user, kept as a hash like a password.
-- Both columns are NULL when there is none; using the code or changing the password clears them.
ALTER TABLE app_user ADD COLUMN password_reset_code_hash VARCHAR(100);
ALTER TABLE app_user ADD COLUMN password_reset_code_expires_at TIMESTAMPTZ;
