export const demoAccounts = new Map([
  ['sanway-demo-customer-a', { accountId: '10000000-0000-4000-8000-000000000001', role: 'CUSTOMER' }],
  ['sanway-demo-customer-b', { accountId: '10000000-0000-4000-8000-000000000002', role: 'CUSTOMER' }],
  ['sanway-demo-owner-a', { accountId: '20000000-0000-4000-8000-000000000001', role: 'RESTAURANT' }],
  ['sanway-demo-owner-b', { accountId: '20000000-0000-4000-8000-000000000002', role: 'RESTAURANT' }]
]);
export const restaurantId = i => '30000000-0000-4000-8000-' + String(i).padStart(12, '0');
export const foodId = (i, j) => '40000000-0000-4000-8000-' + String(i * 100 + j).padStart(12, '0');
const names = ['Purple Table | میز بنفش', 'Urban Grill | کباب شهری', 'Olive Kitchen | آشپزخانه زیتون', 'Saffron House | زعفران', 'Basil Bowl | ریحان', 'Night Bites | لقمه شب', 'Garden Cafe | کافه باغ'];
const dishes = ['Pizza Margherita | پیتزا مارگاریتا', 'Kebab Koobideh | کباب کوبیده', 'Chicken Rice | چلو مرغ', 'Falafel Wrap | فلافل', 'Mushroom Pizza | پیتزا قارچ', 'Grilled Kebab | کباب گریل', 'Caesar Salad | سالاد سزار', 'Veggie Bowl | بشقاب سبزیجات'];
export async function seedDemo(db) {
  await db.transaction(async tx => {
    const existing = (await tx.query('SELECT id FROM restaurants LIMIT 1')).rows;
    if (existing.length) return;
    for (let i = 1; i <= 32; i++) {
      const owner = '20000000-0000-4000-8000-' + String(i).padStart(12, '0');
      await tx.query('INSERT INTO restaurants(id,owner_id,name,address,is_active,menu_version) VALUES($1,$2,$3,$4,1,1)', [restaurantId(i), owner, names[(i-1)%names.length] + (i>names.length ? ' ' + i : ''), 'Tehran | تهران · ' + i]);
      for (let j = 1; j <= dishes.length; j++) {
        await tx.query('INSERT INTO foods(id,restaurant_id,name,description,price,image_url,is_available) VALUES($1,$2,$3,$4,$5,NULL,$6)', [foodId(i,j),restaurantId(i),dishes[j-1], 'Freshly prepared | تازه آماده شده', 95000 + j*10000+i*1000, j === 8 ? 0 : 1]);
      }
    }
  });
}
export async function demoAuthenticate(req) {
  const token = req.get('authorization')?.match(/^Bearer (.+)$/)?.[1];
  return demoAccounts.get(token);
}
