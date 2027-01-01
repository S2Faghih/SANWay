import { DatabaseSync } from 'node:sqlite';

// Local, durable fixture adapter. Serializes transactions (including reads) across requests.
export function sqliteAdapter(path = ':memory:') {
  const db = new DatabaseSync(path);
  db.exec('PRAGMA foreign_keys = ON');
  let queue = Promise.resolve();
  function serial(fn) {
    const task = queue.then(fn);
    queue = task.catch(() => {});
    return task;
  }
  function query(sql, args = []) {
    const ordered = [];
    const compatible = sql.replace(/\$(\d+)/g, (_, n) => { ordered.push(args[Number(n) - 1]); return '?'; });
    const stmt = db.prepare(compatible);
    if (/^\s*SELECT\b/i.test(sql)) return { rows: stmt.all(...ordered), rowCount: 0 };
    return { rows: [], rowCount: Number(stmt.run(...ordered).changes) };
  }
  const tx = { query: async (sql, args) => query(sql, args) };
  return {
    query: (sql, args) => serial(() => query(sql, args)),
    exec: sql => serial(() => db.exec(sql)),
    transaction(fn) {
      return serial(async () => {
        db.exec('BEGIN IMMEDIATE');
        try { const result = await fn(tx); db.exec('COMMIT'); return result; }
        catch (e) { db.exec('ROLLBACK'); throw e; }
      });
    },
    close: () => db.close()
  };
}
