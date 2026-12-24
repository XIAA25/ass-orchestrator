-- The address players open the dashboard on, for the QR code. Empty: the address the page is open on.
ALTER TABLE branding ADD COLUMN player_address VARCHAR(200);
