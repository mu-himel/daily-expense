-- Add the expense type to item costs. The table is created here (if needed)
-- because Flyway runs before Hibernate's ddl-auto.
CREATE TABLE IF NOT EXISTS item_cost (
    id BIGSERIAL PRIMARY KEY,
    item_id BIGINT,
    daily_expense_id BIGINT,
    qty DOUBLE PRECISION,
    unit_price NUMERIC(38, 2),
    total_price NUMERIC(38, 2),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

ALTER TABLE item_cost
    ADD COLUMN IF NOT EXISTS expense_type VARCHAR(255);

ALTER TABLE item_cost
    ADD CONSTRAINT ck_item_cost_expense_type
        CHECK (expense_type IN ('REGULAR', 'FIXED', 'OTC'));
