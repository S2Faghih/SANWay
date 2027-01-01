# SANWay restaurant feature API

Node.js >=22.13.0. Development: npm ci, npm test, npm run demo. The demo listens on localhost, uses a real persistent SQLite database and seeded test accounts, and refuses production mode. It is not an auth service. Do not deploy demo.mjs or fixtures.mjs.

The same store supports PostgreSQL:
```js
import express from "express";
import pg from "pg";
import { createStore, postgresAdapter } from "./store.mjs";
import { createRestaurantRouter } from "./router.mjs";
const pool = new pg.Pool({ connectionString: process.env.DATABASE_URL });
const store = createStore(postgresAdapter(pool));
await store.setup(); // use controlled migrations in the shared server
const app = express();
app.use("/api/v1", createRestaurantRouter({
  store,
  authenticate: verifyExistingSession, // project's real middleware/service, not provided here
}));
```
`verifyExistingSession(req)` must verify the Authorization Bearer token and return `{ accountId, role }` where role is CUSTOMER, RESTAURANT, DRIVER, or COURIER, or null for invalid session. The server checks authorization and restaurant ownership; never trust role/account ID from client input. Restaurant rows must exist with owner_id equal to the registered owner's ID. Establish shared user foreign keys at integration. Set the database connection string only in server environment; no credentials in Git.

JSON endpoints under /api/v1, all authenticated:

| Method | Path | Access | Body / query |
|---|---|---|---|
| GET | /search | CUSTOMER | q, kind=RESTAURANT or FOOD, offset, limit |
| GET | /restaurants/mine | RESTAURANT | own restaurant snapshot |
| GET | /restaurants/:id/menu | CUSTOMER / RESTAURANT | menu snapshot incl. menuVersion |
| PUT | /restaurants/:id | owning RESTAURANT | name, address, isActive |
| POST | /restaurants/:id/foods | owning RESTAURANT | name, description, price, imageUrl (nullable), isAvailable |
| PUT | /restaurants/:id/foods/:foodId | owning RESTAURANT | same as POST |
| DELETE | /restaurants/:id/foods/:foodId | owning RESTAURANT | updated menu |
| GET | /cart | CUSTOMER | snapshot: items, total |
| PUT | /cart/items/:foodId | CUSTOMER | quantity (0 removes; 1..99 updates) |

Search returns items and nextOffset (null on final page), deterministically ordered. Mutation methods return complete updated snapshot. Error responses are HTTP 400/401/403/404/409/500 with JSON code; Android localizes the code. Price is integer toman; SQL uses BIGINT. Availability is validated server-side, not merely in the UI. Each menu edit increases menu_version in the same transaction. PostgreSQL adapter uses serializable write transactions and consistent read snapshots; serialization conflicts return CONFLICT_RETRY. The local demo tests currently exercise SQLite; PostgreSQL integration needs a real database and verified session service.

## Wallet

Wallet tables, store and router live in `wallet.schema.sql`, `wallet-store.mjs` and `wallet-router.mjs`. The local demo mounts the router at `/api/v1` and creates a zero-balance wallet for every demo account, including `sanway-demo-driver-a` and `sanway-demo-courier-a`. It also seeds 60 one-thousand-toman history rows for Customer A when those request IDs are absent. Restarting the demo does not duplicate them. Account and role come only from the bearer token.

| Method | Path | Access | Body / query |
|---|---|---|---|
| GET | /wallet | any demo role | own balance, dataVersion, serverTime |
| GET | /wallet/transactions | any demo role | cursor, limit (default 20, max 50); newest first |
| POST | /wallet/top-ups | any demo role | requestId, amount (integer toman) |

Debit is `store.debit(principal, { requestId, amount })` for tests and later phases. It is not an HTTP route. The same requestId and amount replays the stored transaction. The same requestId with a different amount or type returns 409 `REQUEST_MISMATCH`. An unaffordable debit stores one `FAILED` transaction and does not change the balance. History uses a `createdAt|id` cursor. Successful responses include `requestId`, `serverTime` and `dataVersion`; errors include `code`, `message` and `serverTime`.
