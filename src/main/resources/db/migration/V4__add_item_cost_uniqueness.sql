-- One item can only appear once per daily expense. The service layer rejects
-- duplicates with a 409; this constraint also protects concurrent requests.
ALTER TABLE item_cost
    ADD CONSTRAINT uk_item_cost_daily_expense_item UNIQUE (daily_expense_id, item_id);
