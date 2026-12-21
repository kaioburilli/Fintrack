CREATE TABLE expenses (
    id UUID PRIMARY KEY,
    description VARCHAR(120) NOT NULL,
    category VARCHAR(16) NOT NULL,
    amount NUMERIC(11, 2) NOT NULL,
    expense_date DATE NOT NULL,
    CONSTRAINT ck_expenses_description_length
        CHECK (char_length(description) BETWEEN 1 AND 120),
    CONSTRAINT ck_expenses_category
        CHECK (category IN ('ALIMENTACAO', 'TRANSPORTE', 'MORADIA', 'SAUDE',
                            'EDUCACAO', 'LAZER', 'OUTROS')),
    CONSTRAINT ck_expenses_amount
        CHECK (amount > 0 AND amount <= 999999999.99),
    CONSTRAINT ck_expenses_date
        CHECK (expense_date BETWEEN DATE '0001-01-01' AND DATE '9999-12-31')
);

CREATE INDEX ix_expenses_date_id ON expenses (expense_date DESC, id ASC);
