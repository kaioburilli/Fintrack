ALTER TABLE expenses ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE expenses ADD CONSTRAINT ck_expenses_version CHECK (version >= 0);

ALTER TABLE incomes ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE incomes ADD CONSTRAINT ck_incomes_version CHECK (version >= 0);
