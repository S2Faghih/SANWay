import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import express from 'express';
import { createStore } from './store.mjs';
import { sqliteAdapter } from './sqlite.mjs';
import { createRestaurantRouter } from './router.mjs';
import { seedDemo, demoAuthenticate, restaurantId, foodId } from './fixtures.mjs';
let db, server, base;
const A = 'sanway-demo-customer-a', B = 'sanway-demo-customer-b', OWNER = 'sanway-demo-owner-a', OTHER = 'sanway-demo-owner-b';
before(async () => {
  db = sqliteAdapter();
  const store = createStore(db);
  await store.setup();
  await seedDemo(db);
  const app = express();
  app.use('/api/v1', createRestaurantRouter({ store, authenticate: demoAuthenticate }));
  server = app.listen(0, '127.0.0.1');
  await new Promise(r => server.once('listening', r));
  base = 'http://127.0.0.1:' + server.address().port + '/api/v1';
});
after(async () => { await new Promise(r => server.close(r)); db.close(); });
async function call(token, path, method = 'GET', body) {
  const response = await fetch(base + path, { method, headers: { ...(token ? { authorization: 'Bearer ' + token } : {}), 'content-type': 'application/json' }, ...(body === undefined ? {} : { body: JSON.stringify(body) }) });
  return { status: response.status, data: await response.json() };
}
const rest = '/restaurants/' + restaurantId(1);
const menu = rest + '/menu';
const item = rest + '/foods/' + foodId(1,1);
const cart = '/cart/items/' + foodId(1,1);
test('server authenticates and paginates real restaurant and food searches', async () => {
  assert.equal((await call(null, '/search')).status,401);
  const a = await call(A,'/search?kind=RESTAURANT&limit=12');
  const b = await call(A,'/search?kind=RESTAURANT&limit=12&offset=12');
  const c = await call(A,'/search?kind=RESTAURANT&limit=12&offset=24');
  assert.equal(a.data.items.length,12);
  assert.equal(a.data.nextOffset,12);
  assert.equal(b.data.items.length,12);
  assert.equal(b.data.nextOffset,24);
  assert.equal(c.data.items.length,8);
  assert.equal(c.data.nextOffset,null);
  const all = [...a.data.items, ...b.data.items, ...c.data.items];
  assert.equal(new Set(all.map(x => x.restaurant.id)).size,32);
  console.log('Verified pages: 12 + 12 + 8 = 32 distinct restaurants');
  for (const term of ['Pizza','Kebab','پیتزا','کباب']) {
    const r = await call(A,'/search?kind=FOOD&q='+encodeURIComponent(term)+'&limit=12');
    assert.equal(r.status,200);
    assert.equal(r.data.items.length,12);
    assert.ok(r.data.items.every(x => x.food.name.toLowerCase().includes(term.toLowerCase())));
  }
  assert.deepEqual((await call(A,'/search?q=zzzznonexistent')).data.items,[]);
});
test('fictional venue fixtures are distinct and never overwrite an existing demo database', async () => {
  const first = await call(A,'/search?kind=RESTAURANT&limit=12');
  const second = await call(A,'/search?kind=RESTAURANT&limit=12&offset=12');
  const third = await call(A,'/search?kind=RESTAURANT&limit=12&offset=24');
  const venues = [...first.data.items, ...second.data.items, ...third.data.items].map(x => x.restaurant);
  assert.equal(new Set(venues.map(x => x.name)).size, 32);
  assert.equal(new Set(venues.map(x => x.address)).size, 32);
  assert.ok(venues.some(x => !x.isActive));
  const before = (await call(OWNER,'/restaurants/mine')).data.restaurant;
  await call(OWNER,rest,'PUT',{...before, address:'Test address'});
  await seedDemo(db);
  assert.equal((await call(OWNER,'/restaurants/mine')).data.restaurant.address,'Test address');
  await call(OWNER,rest,'PUT',before);
});
test('restaurant-only writes, ownership, validation, version, price and availability', async () => {
  const before = (await call(A,menu)).data;
  const f = before.foods.find(x => x.id === foodId(1,1));
  const update = { ...f, price: 250000, isAvailable: true };
  assert.equal((await call(A,item,'PUT',update)).status,403);
  assert.equal((await call(OTHER,item,'PUT',update)).status,403);
  assert.equal((await call(OWNER,item,'PUT',{...update,price:-1})).status,400);
  const changed = await call(OWNER,item,'PUT',update);
  assert.equal(changed.status,200);
  assert.equal(changed.data.restaurant.menuVersion,before.restaurant.menuVersion+1);
  assert.equal((await call(A,menu)).data.foods.find(x=>x.id===f.id).price,250000);
  const add = await call(OWNER,rest+'/foods','POST',{name:'Test dish',description:'Demo',price:90000,imageUrl:null,isAvailable:true});
  const created = add.data.foods.find(x=>x.name==='Test dish');
  assert.ok(created);
  assert.equal((await call(OWNER,rest+'/foods/'+created.id,'DELETE')).data.foods.some(x=>x.id===created.id),false);
  const profile = await call(OWNER,rest,'PUT',{name:'Updated restaurant',address:'Tehran',isActive:true});
  assert.equal(profile.data.restaurant.name,'Updated restaurant');
});
test('cart quantity, amount, account isolation, repricing, availability and removal', async () => {
  const added = await call(A,cart,'PUT',{quantity:2});
  assert.equal(added.status,200);
  assert.equal(added.data.total,500000);
  assert.equal((await call(B,'/cart')).data.items.length,0);
  const f = (await call(A,menu)).data.foods.find(x=>x.id===foodId(1,1));
  await call(OWNER,item,'PUT',{...f,price:300000,isAvailable:false});
  const updated = await call(A,'/cart');
  assert.equal(updated.data.total,600000);
  assert.equal(updated.data.items[0].food.isAvailable,false);
  assert.equal((await call(A,cart,'PUT',{quantity:3})).status,409);
  assert.equal((await call(B,cart,'PUT',{quantity:1})).status,409);
  const reduced = await call(A,cart,'PUT',{quantity:1});
  assert.equal(reduced.data.total,300000);
  assert.equal((await call(A,cart,'PUT',{quantity:0})).data.total,0);
  assert.equal((await call(OWNER,cart,'PUT',{quantity:1})).status,403);
});
test('closed restaurant cannot accept new cart lines; server ignores spoofed owner', async () => {
  const r = (await call(OWNER,'/restaurants/mine')).data.restaurant;
  assert.equal((await call(A,'/restaurants/mine')).status,403);
  await call(OWNER,rest,'PUT',{...r,isActive:false});
  assert.equal((await call(A,'/cart/items/'+foodId(1,2),'PUT',{quantity:1,accountId:OWNER})).status,409);
  assert.equal((await call(OTHER,rest,'PUT',{...r,isActive:true,ownerId:r.ownerId})).status,403);
  await call(OWNER,rest,'PUT',{...r,isActive:true});
});
