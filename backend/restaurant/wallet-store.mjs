import { readFile } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';

const schema = await readFile(new URL('./wallet.schema.sql', import.meta.url), 'utf8');
const ROLES = ['CUSTOMER', 'RESTAURANT', 'DRIVER', 'COURIER'];

export class WalletError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
    this.clientMessage = message;
  }
}

const bad = message => { throw new WalletError(400, 'INVALID_INPUT', message); };

function principal(p) {
  if (!p?.accountId || typeof p.accountId !== 'string') {
    throw new WalletError(401, 'UNAUTHORIZED', 'Authentication is required.');
  }
  if (!ROLES.includes(p.role)) throw new WalletError(403, 'FORBIDDEN', 'This role cannot use the wallet.');
  return p;
}

function requestIdOf(value) {
  if (typeof value !== 'string' || !value.trim() || value.trim().length > 128) bad('requestId is required.');
  return value.trim();
}

function amountOf(value) {
  if (!Number.isSafeInteger(value) || value < 1 || value > 1_000_000_000) bad('amount must be a positive integer toman.');
  return value;
}

function stamp() { return new Date().toISOString(); }

let lastCreatedAtMs = 0;
function createdAtStamp() {
  const now = Date.now();
  lastCreatedAtMs = Math.max(now, lastCreatedAtMs + 1);
  return new Date(lastCreatedAtMs).toISOString();
}

function view(row, balance, dataVersion) {
  return {
    requestId: row.request_id,
    serverTime: stamp(),
    dataVersion: Number(dataVersion),
    balance: Number(balance),
    transaction: {
      id: row.id,
      accountId: row.account_id,
      requestId: row.request_id,
      amount: Number(row.amount),
      type: row.type,
      status: row.status,
      createdAt: row.created_at
    }
  };
}

async function loadWallet(tx, accountId) {
  const row = (await tx.query('SELECT balance, data_version FROM wallets WHERE account_id = $1', [accountId])).rows[0];
  if (!row) throw new WalletError(404, 'NOT_FOUND', 'Wallet was not found.');
  return { balance: Number(row.balance), dataVersion: Number(row.data_version) };
}

async function findRequest(tx, accountId, requestId) {
  return (await tx.query(
    'SELECT * FROM wallet_transactions WHERE account_id = $1 AND request_id = $2',
    [accountId, requestId]
  )).rows[0];
}

function sameRequest(existing, amount, type) {
  return Number(existing.amount) === amount && existing.type === type;
}

export function createWalletStore(db) {
  return {
    async setup() { await db.exec(schema); },

    async wallet(p) {
      const account = principal(p);
      return db.transaction(async tx => {
        const wallet = await loadWallet(tx, account.accountId);
        return { accountId: account.accountId, balance: wallet.balance, dataVersion: wallet.dataVersion, serverTime: stamp() };
      }, false);
    },

    async history(p, cursor, limit) {
      const account = principal(p);
      if (!Number.isSafeInteger(limit) || limit < 1 || limit > 50) bad('limit must be from 1 to 50.');
      let createdAt = null;
      let id = null;
      if (cursor != null && cursor !== '') {
        if (typeof cursor !== 'string' || !cursor.includes('|')) bad('cursor is invalid.');
        const split = cursor.indexOf('|');
        createdAt = cursor.slice(0, split);
        id = cursor.slice(split + 1);
        if (!createdAt || !id || Number.isNaN(Date.parse(createdAt))) bad('cursor is invalid.');
      }
      return db.transaction(async tx => {
        const wallet = await loadWallet(tx, account.accountId);
        const rows = (await tx.query(
          `SELECT * FROM wallet_transactions
           WHERE account_id = $1
             AND ($2 IS NULL OR created_at < $2 OR (created_at = $2 AND id < $3))
           ORDER BY created_at DESC, id DESC
           LIMIT $4`,
          [account.accountId, createdAt, id, limit + 1]
        )).rows;
        const page = rows.slice(0, limit);
        const last = page[page.length - 1];
        return {
          accountId: account.accountId,
          balance: wallet.balance,
          dataVersion: wallet.dataVersion,
          serverTime: stamp(),
          items: page.map(row => ({
            id: row.id,
            accountId: row.account_id,
            requestId: row.request_id,
            amount: Number(row.amount),
            type: row.type,
            status: row.status,
            createdAt: row.created_at
          })),
          nextCursor: rows.length > limit ? `${last.created_at}|${last.id}` : null
        };
      }, false);
    },

    async topUp(p, body) {
      const account = principal(p);
      if (!body || typeof body !== 'object' || Array.isArray(body)) bad('A JSON object is required.');
      return apply(db, account.accountId, requestIdOf(body.requestId), amountOf(body.amount), 'TOP_UP');
    },

    // Not a public route. Tests and later ride/food charges call this directly.
    async debit(p, body) {
      const account = principal(p);
      if (!body || typeof body !== 'object' || Array.isArray(body)) bad('A JSON object is required.');
      return apply(db, account.accountId, requestIdOf(body.requestId), amountOf(body.amount), 'DEBIT');
    }
  };
}

async function apply(db, accountId, requestId, amount, type) {
  return db.transaction(async tx => {
    const existing = await findRequest(tx, accountId, requestId);
    const wallet = await loadWallet(tx, accountId);
    if (existing) {
      if (!sameRequest(existing, amount, type)) {
        throw new WalletError(409, 'REQUEST_MISMATCH', 'requestId was already used with a different amount or type.');
      }
      return view(existing, wallet.balance, wallet.dataVersion);
    }
    const failed = type === 'DEBIT' && wallet.balance < amount;
    const id = randomUUID();
    const createdAt = createdAtStamp();
    if (failed) {
      await tx.query(
        'INSERT INTO wallet_transactions(id, account_id, request_id, amount, type, status, created_at) VALUES($1,$2,$3,$4,$5,$6,$7)',
        [id, accountId, requestId, amount, type, 'FAILED', createdAt]
      );
      const current = await loadWallet(tx, accountId);
      return view({ id, account_id: accountId, request_id: requestId, amount, type, status: 'FAILED', created_at: createdAt }, current.balance, current.dataVersion);
    }
    const nextBalance = type === 'TOP_UP' ? wallet.balance + amount : wallet.balance - amount;
    if (!Number.isSafeInteger(nextBalance) || nextBalance < 0) bad('amount is not allowed.');
    const changed = await tx.query(
      'UPDATE wallets SET balance = $1, data_version = data_version + 1 WHERE account_id = $2 AND data_version = $3 AND balance = $4',
      [nextBalance, accountId, wallet.dataVersion, wallet.balance]
    );
    if (!changed.rowCount) throw new WalletError(409, 'CONFLICT_RETRY', 'The wallet changed. Retry this request.');
    await tx.query(
      'INSERT INTO wallet_transactions(id, account_id, request_id, amount, type, status, created_at) VALUES($1,$2,$3,$4,$5,$6,$7)',
      [id, accountId, requestId, amount, type, 'SUCCEEDED', createdAt]
    );
    return view(
      { id, account_id: accountId, request_id: requestId, amount, type, status: 'SUCCEEDED', created_at: createdAt },
      nextBalance,
      wallet.dataVersion + 1
    );
  });
}

export async function ensureWallets(db, accounts) {
  for (const account of accounts) {
    await db.query(
      'INSERT INTO wallets(account_id, balance, data_version) VALUES($1, 0, 0) ON CONFLICT(account_id) DO NOTHING',
      [account.accountId]
    );
  }
}

// Demo-only history. Existing request IDs are left untouched, including a top-up made before seeding.
const DEMO_HISTORY_PAGES = 3;
const DEMO_HISTORY_PAGE_SIZE = 20;
export async function seedDemoHistory(db, accountId, pages = DEMO_HISTORY_PAGES) {
  const count = pages * DEMO_HISTORY_PAGE_SIZE;
  await db.transaction(async tx => {
    const wallet = (await tx.query('SELECT balance, data_version FROM wallets WHERE account_id = $1', [accountId])).rows[0];
    if (!wallet) throw new WalletError(404, 'NOT_FOUND', 'Wallet was not found.');
    let added = 0;
    for (let index = 1; index <= count; index += 1) {
      const requestId = `demo-history-${String(index).padStart(3, '0')}`;
      const existing = (await tx.query(
        'SELECT id FROM wallet_transactions WHERE account_id = $1 AND request_id = $2',
        [accountId, requestId]
      )).rows[0];
      if (existing) continue;
      const createdAt = new Date(Date.UTC(2026, 0, 1, 0, 0, index)).toISOString();
      await tx.query(
        'INSERT INTO wallet_transactions(id, account_id, request_id, amount, type, status, created_at) VALUES($1,$2,$3,$4,$5,$6,$7)',
        [`71000000-0000-4000-8000-${String(index).padStart(12, '0')}`, accountId, requestId, 1_000, 'TOP_UP', 'SUCCEEDED', createdAt]
      );
      added += 1;
    }
    if (!added) return;
    await tx.query(
      'UPDATE wallets SET balance = balance + $1, data_version = data_version + 1 WHERE account_id = $2',
      [added * 1_000, accountId]
    );
  });
}
