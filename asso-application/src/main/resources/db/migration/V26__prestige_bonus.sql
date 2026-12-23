-- The prestige bonus: what duplicates pay is raised by a percentage per prestige, up to a number of prestiges.
ALTER TABLE gacha_settings ADD COLUMN prestige_bonus_percent INTEGER NOT NULL DEFAULT 1;
ALTER TABLE gacha_settings ADD COLUMN max_bonus_prestiges INTEGER NOT NULL DEFAULT 200;

-- With that bonus, a duplicate of 5 coins pays 5.05. Two decimals are always exact: whole coins times a whole percentage.
ALTER TABLE currency_transaction ALTER COLUMN amount TYPE NUMERIC(15, 2);
