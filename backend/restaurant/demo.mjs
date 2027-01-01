import express from 'express';
import { mkdir } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { createStore } from './store.mjs';
import { sqliteAdapter } from './sqlite.mjs';
import { createRestaurantRouter } from './router.mjs';
import { seedDemo, demoAuthenticate } from './fixtures.mjs';

if (process.env.NODE_ENV === 'production') throw new Error('Demo accounts must never run in production.');
await mkdir(new URL('./.local/', import.meta.url), { recursive: true });
const db = sqliteAdapter(fileURLToPath(new URL('./.local/demo.sqlite', import.meta.url)));
const store = createStore(db);
await store.setup();
await seedDemo(db);
const app = express();
app.use('/api/v1', createRestaurantRouter({ store, authenticate: demoAuthenticate }));
const port = Number(process.env.PORT || 8787);
app.listen(port, '127.0.0.1', () => console.log('SANWay local test server: http://127.0.0.1:' + port + '/api/v1/ (ADB reverse port ' + port + ')'));
