-- Benchmark seed data for tenant TENANT_DEMO
-- Fixed account numbers: ownerType(2) + accountType(3) + sequence

INSERT INTO account_owner (tenant_id, owner_id, owner_type, status, data_version, created_at, updated_at)
VALUES
    ('TENANT_DEMO', 'PLATFORM', 'PLATFORM', 'ACTIVE', 0, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
    ('TENANT_DEMO', 'U10001', 'USER', 'ACTIVE', 0, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
    ('TENANT_DEMO', 'M20001', 'MERCHANT', 'ACTIVE', 0, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3));

INSERT INTO account (tenant_id, account_id, account_no, owner_id, owner_type, account_type, currency,
                     ledger_cell_id, normal_balance_direction, status, opened_at, created_at, updated_at)
VALUES
    ('TENANT_DEMO', 'ACC_PLATFORM_RESERVE', '011010000000000001', 'PLATFORM', 'PLATFORM', 'PLATFORM_RESERVE', 'CNY',
     'CELL_DEFAULT', 'DEBIT', 'ACTIVE', CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
    ('TENANT_DEMO', 'ACC_USER_WALLET', '013010000000000001', 'U10001', 'USER', 'USER_WALLET', 'CNY',
     'CELL_DEFAULT', 'CREDIT', 'ACTIVE', CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
    ('TENANT_DEMO', 'ACC_MERCHANT_PAYABLE', '022030000000000001', 'M20001', 'MERCHANT', 'MERCHANT_PAYABLE', 'CNY',
     'CELL_DEFAULT', 'CREDIT', 'ACTIVE', CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3));

INSERT INTO account_balance (tenant_id, account_no, available_balance, frozen_balance, in_transit_balance,
                             previous_day_balance, accounting_date, version, created_at, updated_at)
VALUES
    ('TENANT_DEMO', '011010000000000001', 999999999.0000, 0.0000, 0.0000, 999999999.0000, CURRENT_DATE, 0,
     CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
    ('TENANT_DEMO', '013010000000000001', 100000.0000, 0.0000, 0.0000, 100000.0000, CURRENT_DATE, 0,
     CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
    ('TENANT_DEMO', '022030000000000001', 0.0000, 0.0000, 0.0000, 0.0000, CURRENT_DATE, 0,
     CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3));
