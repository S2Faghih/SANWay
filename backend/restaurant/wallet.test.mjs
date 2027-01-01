import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import express from 'express';
import { sqliteAdapter } from './sqlite.mjs';
import { createWalletStore, ensureWallets, seedDemoHistory } from './wallet-store.mjs';
import { createWalletRouter } from './wallet-router.mjs';
import { demoAccounts, demoAuthenticate } from './fixtures.mjs';

const CUSTOMER = 'sanway-demo-customer-a';
const OTHER = 'sanway-demo-customer-b';
const DRIVER = 'sanway-demo-driver-a';
const COURIER = 'sanway-demo-courier-a';
const CUSTOMER_ID = demoAccounts.get(CUSTOMER).accountId;
let db, server, base, wallets;

before(async () => {
  db = sqliteAdapter();
  wallets = createWalletStore(db);
  await wallets.setup();
  await ensureWallets(db, [...demoAccounts.values()]);
  const app = express();
  app.use('/api/v1', createWalletRouter({ store: wallets, authenticate: demoAuthenticate }));
  server = app.listen(0, '127.0.0.1');
  await new Promise(resolve => server.once('listening', resolve));
  base = 'http://127.0.0.1:' + server.address().port + '/api/v1';
});
after(async () => { await new Promise(resolve => server.close(resolve)); db.close(); });

async function call(token, path, method = 'GET', body) {
  const response = await fetch(base + path, {
    method,
    headers: { ...(token ? { authorization: 'Bearer ' + token } : {}), 'content-type': 'application/json' },
    ...(body === undefined ? {} : { body: JSON.stringify(body) })
  });
  return { status: response.status, data: await response.json() };
}

test('top-up, exact replay, conflicting replay and a second top-up', async () => {
  const first = await call(CUSTOMER, '/wallet/top-ups', 'POST', { requestId: 'top-up-1', amount: 100_000 });
  assert.equal(first.status, 200);
  assert.equal(first.data.balance, 100_000);
  assert.equal(first.data.dataVersion, 1);
  assert.equal(first.data.requestId, 'top-up-1');
  assert.equal(first.data.transaction.status, 'SUCCEEDED');
  assert.equal(Number.isNaN(Date.parse(first.data.serverTime)), false);
  assert.equal(Number.isNaN(Date.parse(first.data.transaction.createdAt)), false);

  const replay = await call(CUSTOMER, '/wallet/top-ups', 'POST', { requestId: 'top-up-1', amount: 100_000, accountId: OTHER });
  assert.equal(replay.status, 200);
  assert.equal(replay.data.transaction.id, first.data.transaction.id);
  assert.equal(replay.data.balance, 100_000);
  assert.equal(replay.data.dataVersion, 1);

  const mismatch = await call(CUSTOMER, '/wallet/top-ups', 'POST', { requestId: 'top-up-1', amount: 50_000 });
  assert.equal(mismatch.status, 409);
  assert.equal(mismatch.data.code, 'REQUEST_MISMATCH');
  assert.equal(typeof mismatch.data.message, 'string');
  assert.equal(Number.isNaN(Date.parse(mismatch.data.serverTime)), false);
  assert.equal((await call(CUSTOMER, '/wallet')).data.balance, 100_000);

  const second = await call(CUSTOMER, '/wallet/top-ups', 'POST', { requestId: 'top-up-2', amount: 25_000 });
  assert.equal(second.status, 200);
  assert.equal(second.data.balance, 125_000);
  assert.equal(second.data.dataVersion, 2);
  assert.notEqual(second.data.transaction.id, first.data.transaction.id);
});

test('an insufficient debit is recorded once and its retry returns that result', async () => {
  const before = await call(CUSTOMER, '/wallet');
  const denied = await wallets.debit(demoAccounts.get(CUSTOMER), { requestId: 'debit-too-much', amount: 1_000_000 });
  assert.equal(denied.transaction.status, 'FAILED');
  assert.equal(denied.balance, before.data.balance);
  assert.equal(denied.dataVersion, before.data.dataVersion);
  const retry = await wallets.debit(demoAccounts.get(CUSTOMER), { requestId: 'debit-too-much', amount: 1_000_000 });
  assert.deepEqual(retry.transaction, denied.transaction);
  assert.equal((await call(CUSTOMER, '/wallet')).data.balance, before.data.balance);
  const changed = await wallets.debit(demoAccounts.get(CUSTOMER), { requestId: 'debit-too-much', amount: 1 }).catch(error => error);
  assert.equal(changed.status, 409);
  assert.equal(changed.code, 'REQUEST_MISMATCH');
  const retyped = await wallets.topUp(demoAccounts.get(CUSTOMER), { requestId: 'debit-too-much', amount: 1_000_000 }).catch(error => error);
  assert.equal(retyped.status, 409);
  assert.equal(retyped.code, 'REQUEST_MISMATCH');
});

test('two concurrent 80000 debits from 100000 leave exactly 20000', async () => {
  const driver = demoAccounts.get(DRIVER);
  const funded = await wallets.topUp(driver, { requestId: 'driver-fund', amount: 100_000 });
  assert.equal(funded.balance, 100_000);
  const results = await Promise.allSettled([
    wallets.debit(driver, { requestId: 'race-1', amount: 80_000 }),
    wallets.debit(driver, { requestId: 'race-2', amount: 80_000 })
  ]);
  const fulfilled = results.filter(result => result.status === 'fulfilled').map(result => result.value);
  const succeeded = fulfilled.filter(result => result.transaction.status === 'SUCCEEDED');
  const failed = fulfilled.filter(result => result.transaction.status === 'FAILED');
  assert.equal(succeeded.length, 1);
  assert.equal(failed.length, 1);
  assert.equal(succeeded[0].balance, 20_000);
  const wallet = await wallets.wallet(driver);
  assert.equal(wallet.balance, 20_000);
  assert.equal(wallet.accountId, driver.accountId);
});

test('tokens isolate accounts and every role can read its own wallet', async () => {
  assert.equal((await call(null, '/wallet')).status, 401);
  const spoofed = await call(OTHER, '/wallet/top-ups', 'POST', { requestId: 'top-up-1', amount: 100_000, accountId: CUSTOMER_ID });
  assert.equal(spoofed.status, 200);
  assert.equal(spoofed.data.transaction.accountId, demoAccounts.get(OTHER).accountId);
  assert.equal(spoofed.data.balance, 100_000);
  assert.equal((await call(CUSTOMER, '/wallet')).data.balance, 125_000);
  for (const token of [DRIVER, COURIER, 'sanway-demo-owner-a']) {
    const wallet = await call(token, '/wallet');
    assert.equal(wallet.status, 200);
    assert.equal(wallet.data.accountId, demoAccounts.get(token).accountId);
  }
  const hidden = await call(CUSTOMER, '/wallet/debits', 'POST', { requestId: 'hidden', amount: 1 });
  assert.equal(hidden.status, 404);
  assert.equal(hidden.data.code, 'NOT_FOUND');
});

test('history is newest first and a cursor does not skip or duplicate rows', async () => {
  const courier = demoAccounts.get(COURIER);
  for (let index = 1; index <= 25; index++) {
    await wallets.topUp(courier, { requestId: 'page-' + String(index).padStart(2, '0'), amount: 1_000 });
  }
  const first = await call(COURIER, '/wallet/transactions?limit=20');
  assert.equal(first.status, 200);
  assert.equal(first.data.items.length, 20);
  assert.ok(first.data.nextCursor);
  assert.deepEqual(first.data.items.map(item => item.requestId), Array.from({ length: 20 }, (_, index) => 'page-' + String(25 - index).padStart(2, '0')));
  const during = await wallets.topUp(courier, { requestId: 'page-newer', amount: 1_000 });
  const second = await call(COURIER, '/wallet/transactions?limit=20&cursor=' + encodeURIComponent(first.data.nextCursor));
  assert.equal(second.data.items.map(item => item.requestId).join(','), 'page-05,page-04,page-03,page-02,page-01');
  assert.equal(second.data.nextCursor, null);
  const seen = new Set([...first.data.items, ...second.data.items].map(item => item.id));
  assert.equal(seen.size, 25);
  assert.equal(seen.has(during.transaction.id), false);
  assert.equal((await call(OTHER, '/wallet/transactions?limit=20')).data.items.some(item => item.accountId === courier.accountId), false);
});

test('demo history seeds several pages once and leaves other accounts empty', async () => {
  const before = await wallets.wallet(demoAccounts.get(CUSTOMER));
  await seedDemoHistory(db, CUSTOMER_ID);
  await seedDemoHistory(db, CUSTOMER_ID);
  const after = await wallets.wallet(demoAccounts.get(CUSTOMER));
  assert.equal(after.balance, before.balance + 60_000);
  assert.equal(after.dataVersion, before.dataVersion + 1);
  const page = await wallets.history(demoAccounts.get(CUSTOMER), null, 20);
  assert.equal(page.items.length, 20);
  assert.equal(page.items[0].requestId, 'top-up-2');
  assert.equal(page.items.at(-1).requestId, 'demo-history-042');
  const tail = await wallets.history(demoAccounts.get(CUSTOMER), page.nextCursor, 50);
  assert.equal(tail.items.filter(item => item.requestId.startsWith('demo-history-')).length, 41);
  assert.equal((await wallets.history(demoAccounts.get(DRIVER), null, 20)).items.some(item => item.requestId.startsWith('demo-history-')), false);
});
