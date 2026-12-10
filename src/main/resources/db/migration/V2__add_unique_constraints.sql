-- Enforce the duplicate checks that were previously only done in application code.
CREATE TABLE IF NOT EXISTS monthly_expense (
    id BIGSERIAL PRIMARY KEY,
    number_of_month INTEGER,
    year INTEGER,
    budget_amount NUMERIC(38, 2),
    running_cost NUMERIC(38, 2),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

ALTER TABLE product
    ADD CONSTRAINT uk_product_name UNIQUE (name);

ALTER TABLE monthly_expense
    ADD CONSTRAINT uk_monthly_expense_month_year UNIQUE (number_of_month, year);
