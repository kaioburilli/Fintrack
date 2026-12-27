CREATE TABLE incomes (
    id UUID PRIMARY KEY,
    description VARCHAR(120) NOT NULL,
    category VARCHAR(16) NOT NULL,
    amount NUMERIC(11, 2) NOT NULL,
    received_date DATE NOT NULL,
    CONSTRAINT ck_incomes_description_length
        CHECK (char_length(description) BETWEEN 1 AND 120),
    CONSTRAINT ck_incomes_category
        CHECK (category IN ('SALARIO', 'FREELANCE', 'RENDIMENTOS', 'REEMBOLSO',
                            'VENDAS', 'PRESENTE', 'OUTROS')),
    CONSTRAINT ck_incomes_amount
        CHECK (amount > 0 AND amount <= 999999999.99),
    CONSTRAINT ck_incomes_date
        CHECK (received_date BETWEEN DATE '0001-01-01' AND DATE '9999-12-31')
);

CREATE INDEX ix_incomes_date_id ON incomes (received_date DESC, id ASC);
