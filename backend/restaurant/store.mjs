import { readFile } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';

const schema = await readFile(new URL('./schema.sql', import.meta.url), 'utf8');

export class ApiError extends Error {
  constructor(status, code) { super(code); this.status = status; this.code = code; }
}
const bad = () => { throw new ApiError(400, 'INVALID_INPUT'); };
const text = (value, max, required = true) => {
  if (typeof value !== 'string' || value.length > max || (required && !value.trim())) bad();
  return value.trim();
};
const bool = value => { if (typeof value !== 'boolean') bad(); return Number(value); };
const amount = value => {
  if (!Number.isSafeInteger(value) || value < 1 || value > 1_000_000_000) bad();
  return value;
};
const id = value => text(value, 128);
const restaurant = r => ({ id: r.id, ownerId: r.owner_id, name: r.name, address: r.address, isActive: !!r.is_active, menuVersion: Number(r.menu_version) });
const food = f => ({ id: f.id, restaurantId: f.restaurant_id, name: f.name, description: f.description, price: Number(f.price), imageUrl: f.image_url, isAvailable: !!f.is_available });
function requireRole(p, role) {
  if (!p?.accountId) throw new ApiError(401, 'UNAUTHORIZED');
  if (p.role !== role) throw new ApiError(403, 'FORBIDDEN');
}
function readRole(p) {
  if (!p?.accountId) throw new ApiError(401, 'UNAUTHORIZED');
  if (!['CUSTOMER', 'RESTAURANT'].includes(p.role)) throw new ApiError(403, 'FORBIDDEN');
}
async function findRestaurant(tx, restaurantId) {
  const r = (await tx.query('SELECT * FROM restaurants WHERE id = $1', [restaurantId])).rows[0];
  if (!r) throw new ApiError(404, 'NOT_FOUND');
  return r;
}
async function owned(tx, p, restaurantId) {
  requireRole(p, 'RESTAURANT');
  const r = await findRestaurant(tx, restaurantId);
  if (r.owner_id !== p.accountId) throw new ApiError(403, 'FORBIDDEN');
  return r;
}
async function snapshot(tx, restaurantId) {
  const r = await findRestaurant(tx, restaurantId);
  const f = (await tx.query('SELECT * FROM foods WHERE restaurant_id = $1 ORDER BY name, id', [restaurantId])).rows;
  return { restaurant: restaurant(r), foods: f.map(food) };
}
function foodInput(body) {
  if (!body || typeof body !== 'object') bad();
  let imageUrl = body.imageUrl == null || body.imageUrl === '' ? null : text(body.imageUrl, 500);
  if (imageUrl && !/^https:\/\//i.test(imageUrl)) bad();
  return [text(body.name, 100), text(body.description, 600, false), amount(body.price), imageUrl, bool(body.isAvailable)];
}
async function bump(tx, restaurantId) {
  await tx.query('UPDATE restaurants SET menu_version = menu_version + 1 WHERE id = $1', [restaurantId]);
}

export function createStore(db) {
  return {
    async setup() { await db.exec(schema); },
    async mine(p) {
      requireRole(p, 'RESTAURANT');
      return db.transaction(async tx => {
        const r = (await tx.query('SELECT id FROM restaurants WHERE owner_id = $1', [p.accountId])).rows[0];
        if (!r) throw new ApiError(404, 'NOT_FOUND');
        return snapshot(tx, r.id);
      }, false);
    },
    async menu(p, restaurantId) {
      readRole(p);
      return db.transaction(tx => snapshot(tx, id(restaurantId)), false);
    },
    async updateRestaurant(p, restaurantId, body) {
      if (!body || typeof body !== 'object') bad();
      return db.transaction(async tx => {
        await owned(tx, p, restaurantId);
        await tx.query('UPDATE restaurants SET name = $1, address = $2, is_active = $3, menu_version = menu_version + 1 WHERE id = $4', [text(body.name, 100), text(body.address, 300), bool(body.isActive), restaurantId]);
        return snapshot(tx, restaurantId);
      });
    },
    async addFood(p, restaurantId, body) {
      return db.transaction(async tx => {
        await owned(tx, p, restaurantId);
        const f = foodInput(body);
        await tx.query('INSERT INTO foods(id, restaurant_id, name, description, price, image_url, is_available) VALUES($1,$2,$3,$4,$5,$6,$7)', [randomUUID(), restaurantId, ...f]);
        await bump(tx, restaurantId);
        return snapshot(tx, restaurantId);
      });
    },
    async updateFood(p, restaurantId, foodId, body) {
      return db.transaction(async tx => {
        await owned(tx, p, restaurantId);
        const f = foodInput(body);
        const result = await tx.query('UPDATE foods SET name=$1, description=$2, price=$3, image_url=$4, is_available=$5 WHERE restaurant_id=$6 AND id=$7', [...f, restaurantId, id(foodId)]);
        if (!result.rowCount) throw new ApiError(404, 'NOT_FOUND');
        await bump(tx, restaurantId);
        return snapshot(tx, restaurantId);
      });
    },
    async removeFood(p, restaurantId, foodId) {
      return db.transaction(async tx => {
        await owned(tx, p, restaurantId);
        const result = await tx.query('DELETE FROM foods WHERE restaurant_id=$1 AND id=$2', [restaurantId, id(foodId)]);
        if (!result.rowCount) throw new ApiError(404, 'NOT_FOUND');
        await bump(tx, restaurantId);
        return snapshot(tx, restaurantId);
      });
    },
    async search(p, q, kind, offset, limit) {
      requireRole(p, 'CUSTOMER');
      if (!['RESTAURANT', 'FOOD'].includes(kind) || !Number.isSafeInteger(offset) || offset < 0 ||
          !Number.isSafeInteger(limit) || limit < 1 || limit > 50) bad();
      const query = text(q, 100, false).toLowerCase();
      // Escape LIKE metacharacters so search text is literal.
      const pattern = '%' + query.replace(/[!%_]/g, m => '!' + m) + '%';
      const hits = kind === 'RESTAURANT'
        ? await db.query("SELECT * FROM restaurants WHERE LOWER(name) LIKE $1 ESCAPE '!' OR LOWER(address) LIKE $1 ESCAPE '!' ORDER BY name, id LIMIT $2 OFFSET $3", [pattern, limit + 1, offset])
        : await db.query("SELECT f.*, r.name AS restaurant_name, r.is_active FROM foods f JOIN restaurants r ON r.id=f.restaurant_id WHERE LOWER(f.name) LIKE $1 ESCAPE '!' OR LOWER(f.description) LIKE $1 ESCAPE '!' ORDER BY f.name,f.id LIMIT $2 OFFSET $3", [pattern, limit + 1, offset]);
      const items = hits.rows.slice(0, limit).map(r => kind === 'RESTAURANT'
        ? { restaurant: restaurant(r), food: null, restaurantName: r.name, restaurantActive: !!r.is_active }
        : { restaurant: null, food: food(r), restaurantName: r.restaurant_name, restaurantActive: !!r.is_active });
      return { items, nextOffset: hits.rows.length > limit ? offset + limit : null };
    },
    async cart(p) {
      requireRole(p, 'CUSTOMER');
      return db.transaction(tx => cartSnapshot(tx, p.accountId), false);
    },
    async setQuantity(p, foodId, quantity) {
      requireRole(p, 'CUSTOMER');
      if (!Number.isSafeInteger(quantity) || quantity < 0 || quantity > 99) bad();
      return db.transaction(async tx => {
        if (quantity === 0) {
          await tx.query('DELETE FROM cart_items WHERE account_id=$1 AND food_id=$2', [p.accountId, id(foodId)]);
        } else {
          const f = (await tx.query('SELECT f.is_available, r.is_active FROM foods f JOIN restaurants r ON r.id=f.restaurant_id WHERE f.id=$1', [id(foodId)])).rows[0];
          if (!f) throw new ApiError(404, 'NOT_FOUND');
          const old = (await tx.query('SELECT quantity FROM cart_items WHERE account_id=$1 AND food_id=$2', [p.accountId, foodId])).rows[0];
          if ((!f.is_available || !f.is_active) && quantity > (old?.quantity ?? 0)) throw new ApiError(409, 'FOOD_UNAVAILABLE');
          await tx.query('INSERT INTO cart_items(account_id,food_id,quantity) VALUES($1,$2,$3) ON CONFLICT(account_id,food_id) DO UPDATE SET quantity=excluded.quantity', [p.accountId, foodId, quantity]);
        }
        return cartSnapshot(tx, p.accountId);
      });
    }
  };
}
async function cartSnapshot(tx, accountId) {
  const rows = (await tx.query('SELECT f.*, c.quantity, r.name AS restaurant_name,r.is_active FROM cart_items c JOIN foods f ON c.food_id=f.id JOIN restaurants r ON r.id=f.restaurant_id WHERE c.account_id=$1 ORDER BY r.name, f.name, f.id', [accountId])).rows;
  const items = rows.map(r => ({ food: food(r), restaurantName: r.restaurant_name, restaurantActive: !!r.is_active, quantity: Number(r.quantity) }));
  return { items, total: items.reduce((sum, item) => sum + item.food.price * item.quantity, 0) };
}

// PostgreSQL adapter: production integration with the team's existing pool.
export function postgresAdapter(pool) {
  return {
    query: (sql, args = []) => pool.query(sql, args),
    exec: sql => pool.query(sql),
    async transaction(fn, write = true) {
      const client = await pool.connect();
      try {
        await client.query(write ? 'BEGIN ISOLATION LEVEL SERIALIZABLE' : 'BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY');
        const result = await fn(client);
        await client.query('COMMIT');
        return result;
      } catch (error) {
        await client.query('ROLLBACK');
        if (error.code === '40001') throw new ApiError(409, 'CONFLICT_RETRY');
        throw error;
      } finally { client.release(); }
    }
  };
}
