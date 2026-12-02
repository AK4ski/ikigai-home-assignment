-- Demo data for trying the API by hand. Each insert skips rows that already exist.
-- Every plan has one deposit on each side of a day limit: basic 30 and 31, student 365 and 366, premium 45 and 46.

INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (1, 'basic', 30, 10000.00) ON CONFLICT DO NOTHING;
INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (2, 'basic', 31, 10000.00) ON CONFLICT DO NOTHING;
INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (3, 'student', 365, 10000.00) ON CONFLICT DO NOTHING;
INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (4, 'student', 366, 10000.00) ON CONFLICT DO NOTHING;
INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (5, 'premium', 45, 10000.00) ON CONFLICT DO NOTHING;
INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (6, 'premium', 46, 10000.00) ON CONFLICT DO NOTHING;

INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES (1, 2, 100.00, DATE '2026-01-15') ON CONFLICT DO NOTHING;
INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES (2, 2, 250.00, DATE '2026-02-10') ON CONFLICT DO NOTHING;
INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES (3, 6, 500.00, DATE '2026-03-01') ON CONFLICT DO NOTHING;
