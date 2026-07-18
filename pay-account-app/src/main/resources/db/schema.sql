-- ai-pay-account 开发环境单库 schema（H2/MySQL 兼容）

CREATE TABLE IF NOT EXISTS account_owner (
  owner_id        BIGINT       NOT NULL,
  owner_type      TINYINT      NOT NULL,
  owner_name      VARCHAR(128) NOT NULL,
  status          TINYINT      NOT NULL DEFAULT 1,
  ext_info        VARCHAR(2048),
  create_time     TIMESTAMP    NOT NULL,
  update_time     TIMESTAMP    NOT NULL,
  PRIMARY KEY (owner_id, owner_type)
);

CREATE TABLE IF NOT EXISTS account (
  account_no      VARCHAR(32)  NOT NULL,
  owner_id        BIGINT       NOT NULL,
  owner_type      TINYINT      NOT NULL,
  account_type    SMALLINT     NOT NULL,
  currency        CHAR(3)      NOT NULL DEFAULT 'CNY',
  status          TINYINT      NOT NULL DEFAULT 1,
  create_time     TIMESTAMP    NOT NULL,
  update_time     TIMESTAMP    NOT NULL,
  PRIMARY KEY (account_no)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_owner_type ON account (owner_type, owner_id, account_type, currency);

CREATE TABLE IF NOT EXISTS account_balance (
  account_no      VARCHAR(32)    NOT NULL,
  available       DECIMAL(18,2)  NOT NULL DEFAULT 0,
  frozen          DECIMAL(18,2)  NOT NULL DEFAULT 0,
  in_transit      DECIMAL(18,2)  NOT NULL DEFAULT 0,
  version         INT            NOT NULL DEFAULT 0,
  update_time     TIMESTAMP      NOT NULL,
  PRIMARY KEY (account_no)
);

CREATE TABLE IF NOT EXISTS account_transaction (
  txn_no          VARCHAR(32)    NOT NULL,
  biz_no          VARCHAR(64)    NOT NULL,
  biz_type        TINYINT        NOT NULL,
  owner_id        BIGINT,
  owner_type      TINYINT,
  total_amount    DECIMAL(18,2)  NOT NULL,
  status          TINYINT        NOT NULL,
  memo            VARCHAR(256),
  create_time     TIMESTAMP      NOT NULL,
  update_time     TIMESTAMP      NOT NULL,
  PRIMARY KEY (txn_no)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_biz ON account_transaction (biz_no, biz_type);

CREATE TABLE IF NOT EXISTS account_entry (
  entry_id        BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
  entry_no        VARCHAR(32)    NOT NULL,
  txn_no          VARCHAR(32)    NOT NULL,
  account_no      VARCHAR(32)    NOT NULL,
  direction       TINYINT        NOT NULL,
  amount          DECIMAL(18,2)  NOT NULL,
  before_avail    DECIMAL(18,2)  NOT NULL,
  after_avail     DECIMAL(18,2)  NOT NULL,
  before_frozen   DECIMAL(18,2)  NOT NULL DEFAULT 0,
  after_frozen    DECIMAL(18,2)  NOT NULL DEFAULT 0,
  create_time     TIMESTAMP      NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_entry_no ON account_entry (entry_no);

CREATE TABLE IF NOT EXISTS ledger_entry (
  ledger_id       BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
  ledger_no       VARCHAR(32)    NOT NULL,
  txn_no          VARCHAR(32)    NOT NULL,
  subject_code    VARCHAR(16)    NOT NULL,
  direction       TINYINT        NOT NULL,
  amount          DECIMAL(18,2)  NOT NULL,
  biz_date        DATE           NOT NULL,
  sync_status     TINYINT        NOT NULL DEFAULT 0,
  create_time     TIMESTAMP      NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_ledger_no ON ledger_entry (ledger_no);

CREATE TABLE IF NOT EXISTS subject (
  subject_code    VARCHAR(16)  NOT NULL PRIMARY KEY,
  subject_name    VARCHAR(64)  NOT NULL,
  subject_type    TINYINT      NOT NULL,
  parent_code     VARCHAR(16),
  status          TINYINT      NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS subject_account_mapping (
  id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  account_type    SMALLINT     NOT NULL,
  subject_code    VARCHAR(16)  NOT NULL,
  direction       TINYINT      NOT NULL,
  status          TINYINT      NOT NULL DEFAULT 1
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_account_type ON subject_account_mapping (account_type);

CREATE TABLE IF NOT EXISTS merchant_payable_suspend (
  id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
  merchant_id     BIGINT         NOT NULL,
  biz_no          VARCHAR(64)    NOT NULL,
  suspend_amount  DECIMAL(18,2)  NOT NULL,
  settled_amount  DECIMAL(18,2)  NOT NULL DEFAULT 0,
  status          TINYINT        NOT NULL,
  create_time     TIMESTAMP      NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_suspend_biz ON merchant_payable_suspend (biz_no);
