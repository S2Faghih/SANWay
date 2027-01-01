import express from 'express';
import { mkdir } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { createStore } from './store.mjs';
import { sqliteAdapter } from './sqlite.mjs';
import { createRestaurantRouter } from './router.mjs';
import { createWalletStore, ensureWallets, seedDemoHistory } from './wallet-store.mjs';
import { createWalletRouter } from './wallet-router.mjs';
import { seedDemo, demoAuthenticate, demoAccounts } from './fixtures.mjs';

if (process.env.NODE_ENV === 'production') throw new Error('Demo accounts must never run in production.');
await mkdir(new URL('./.local/', import.meta.url), { recursive: true });
const db = sqliteAdapter(fileURLToPath(new URL('./.local/demo.sqlite', import.meta.url)));
const store = createStore(db);
await store.setup();
await seedDemo(db);
const wallets = createWalletStore(db);
await wallets.setup();
await ensureWallets(db, [...demoAccounts.values()]);
await seedDemoHistory(db, demoAccounts.get('sanway-demo-customer-a').accountId);
const app = express();
// Local diagnostics: demonstrate real server-side pagination without delaying the app.
app.use('/api/v1/search', (req, res, next) => {
  res.on('finish', () => {
    console.log('[paging] kind=%s offset=%s limit=%s status=%s',
      req.query.kind ?? 'RESTAURANT', req.query.offset ?? '0', req.query.limit ?? '12', res.statusCode);
  });
  next();
});
app.use('/api/v1', createRestaurantRouter({ store, authenticate: demoAuthenticate }));
app.use('/api/v1', createWalletRouter({ store: wallets, authenticate: demoAuthenticate }));
const port = Number(process.env.PORT || 8787);
app.listen(port, '127.0.0.1', () => console.log('SANWay local test server: http://127.0.0.1:' + port + '/api/v1/ (ADB reverse port ' + port + ')'));
