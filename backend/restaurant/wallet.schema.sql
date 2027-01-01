CREATE TABLE IF NOT EXISTS wallets (
  account_id TEXT PRIMARY KEY,
  balance BIGINT NOT NULL CHECK (balance >= 0),
  data_version BIGINT NOT NULL DEFAULT 0 CHECK (data_version >= 0)
);
CREATE TABLE IF NOT EXISTS wallet_transactions (
  id TEXT PRIMARY KEY,
  account_id TEXT NOT NULL,
  request_id TEXT NOT NULL,
  amount BIGINT NOT NULL CHECK (amount > 0 AND amount <= 1000000000),
  type TEXT NOT NULL CHECK (type IN ('TOP_UP', 'DEBIT')),
  status TEXT NOT NULL CHECK (status IN ('SUCCEEDED', 'FAILED')),
  created_at TEXT NOT NULL,
  UNIQUE (account_id, request_id)
);
CREATE INDEX IF NOT EXISTS wallet_transactions_history_idx
  ON wallet_transactions (account_id, created_at DESC, id DESC);
