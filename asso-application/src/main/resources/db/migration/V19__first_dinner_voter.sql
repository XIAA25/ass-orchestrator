-- Who cast the first vote of a poll, and when. Kept when they change or withdraw that vote, which dinner_response does not
-- remember. Empty while nobody voted, and for polls older than this migration.
ALTER TABLE dinner_poll ADD COLUMN first_voter_id BIGINT;
ALTER TABLE dinner_poll ADD COLUMN first_voted_at TIMESTAMPTZ;
ALTER TABLE dinner_poll ADD CONSTRAINT fk_dinner_poll_first_voter
    FOREIGN KEY (first_voter_id) REFERENCES app_user (id) ON DELETE NO ACTION;
CREATE INDEX ix_dinner_poll_first_voter_id ON dinner_poll (first_voter_id);
