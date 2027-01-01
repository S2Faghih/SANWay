CREATE TABLE IF NOT EXISTS restaurants (
  id TEXT PRIMARY KEY,
  owner_id TEXT NOT NULL UNIQUE,
  name TEXT NOT NULL,
  address TEXT NOT NULL,
  is_active INTEGER NOT NULL CHECK (is_active IN (0, 1)),
  menu_version BIGINT NOT NULL DEFAULT 1 CHECK (menu_version > 0)
);
CREATE TABLE IF NOT EXISTS foods (
  id TEXT PRIMARY KEY,
  restaurant_id TEXT NOT NULL REFERENCES restaurants(id) ON DELETE CASCADE,
  name TEXT NOT NULL,
  description TEXT NOT NULL,
  price BIGINT NOT NULL CHECK (price > 0 AND price <= 1000000000),
  image_url TEXT,
  is_available INTEGER NOT NULL CHECK (is_available IN (0, 1))
);
CREATE INDEX IF NOT EXISTS foods_restaurant_idx ON foods(restaurant_id, id);
CREATE TABLE IF NOT EXISTS cart_items (
  account_id TEXT NOT NULL,
  food_id TEXT NOT NULL REFERENCES foods(id) ON DELETE CASCADE,
  quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 99),
  PRIMARY KEY (account_id, food_id)
);
