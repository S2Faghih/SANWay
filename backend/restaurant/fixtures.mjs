export const demoAccounts = new Map([
  ['sanway-demo-customer-a', { accountId: '10000000-0000-4000-8000-000000000001', role: 'CUSTOMER' }],
  ['sanway-demo-customer-b', { accountId: '10000000-0000-4000-8000-000000000002', role: 'CUSTOMER' }],
  ['sanway-demo-owner-a', { accountId: '20000000-0000-4000-8000-000000000001', role: 'RESTAURANT' }],
  ['sanway-demo-owner-b', { accountId: '20000000-0000-4000-8000-000000000002', role: 'RESTAURANT' }],
  ['sanway-demo-driver-a', { accountId: '50000000-0000-4000-8000-000000000001', role: 'DRIVER' }],
  ['sanway-demo-courier-a', { accountId: '60000000-0000-4000-8000-000000000001', role: 'COURIER' }]
]);
export const restaurantId = i => '30000000-0000-4000-8000-' + String(i).padStart(12, '0');
export const foodId = (i, j) => '40000000-0000-4000-8000-' + String(i * 100 + j).padStart(12, '0');
// Fictional test venues only. Stable IDs/owners keep existing tests and contracts compatible.
const venues = [
  ['Purple Table', 'میز بنفش', 'Valiasr Street', 'خیابان ولیعصر'],
  ['Urban Grill', 'کباب شهری', 'Vanak', 'ونک'],
  ['Olive Kitchen', 'آشپزخانه زیتون', 'Jordan', 'جردن'],
  ['Saffron House', 'خانه زعفران', 'Tajrish', 'تجریش'],
  ['Basil Bowl', 'کاسه ریحان', 'Yousefabad', 'یوسف‌آباد'],
  ['Night Bites', 'لقمه شب', 'Saadatabad', 'سعادت‌آباد'],
  ['Garden Cafe', 'کافه باغ', 'Niavaran', 'نیاوران'],
  ['Stone Oven', 'تنور سنگی', 'Ferdows', 'فردوس'],
  ['Teal Lounge', 'لانژ فیروزه‌ای', 'Farmanieh', 'فرمانیه'],
  ['Purple Table — Central', 'میز بنفش مرکزی', 'Enghelab', 'انقلاب'],
  ['Urban Grill — West', 'کباب شهری غرب', 'Shahrak-e Gharb', 'شهرک غرب'],
  ['Olive Kitchen — Park', 'زیتون پارک', 'Park-e Mellat', 'پارک ملت'],
  ['Saffron House — North', 'خانه زعفران شمال', 'Elahieh', 'الهیه'],
  ['Basil Bowl — Market', 'ریحان بازار', 'Grand Bazaar', 'بازار بزرگ'],
  ['Night Bites — East', 'لقمه شب شرق', 'Narmak', 'نارمک'],
  ['Garden Cafe — Terrace', 'کافه باغ تراس', 'Darband', 'دربند'],
  ['Stone Oven — Bistro', 'بیسترو تنور سنگی', 'Gisha', 'گیشا'],
  ['Teal Lounge — Atrium', 'فیروزه آتریوم', 'Pardis', 'پردیس'],
  ['Purple Table — Courtyard', 'میز بنفش حیاط', 'Sohrevardi', 'سهروردی'],
  ['Urban Grill — Charcoal', 'کباب شهری زغالی', 'Tehranpars', 'تهرانپارس'],
  ['Olive Kitchen — Fresh', 'زیتون تازه', 'Qeytarieh', 'قیطریه'],
  ['Saffron House — Heritage', 'زعفران سنتی', 'Baharestan', 'بهارستان'],
  ['Basil Bowl — Green', 'ریحان سبز', 'Poonak', 'پونک'],
  ['Night Bites — Express', 'لقمه شب سریع', 'Sattarkhan', 'ستارخان'],
  ['Garden Cafe — Bloom', 'کافه باغ شکوفه', 'Aghdasieh', 'اقدسیه'],
  ['Stone Oven — Artisan', 'تنور سنگی دست‌ساز', 'Mirdamad', 'میرداماد'],
  ['Teal Lounge — Gallery', 'فیروزه گالری', 'Karim Khan', 'کریم‌خان'],
  ['Purple Table — Studio', 'میز بنفش استودیو', 'Fatemi', 'فاطمی'],
  ['Urban Grill — Flame', 'کباب شهری شعله', 'Shariati', 'شریعتی'],
  ['Olive Kitchen — Grove', 'باغ زیتون', 'Dezashib', 'دزاشیب'],
  ['Saffron House — Garden', 'باغ زعفران', 'Pasdaran', 'پاسداران'],
  ['Garden Cafe — Spring', 'کافه باغ بهار', 'Zafar', 'ظفر']
];
const dishes = [
  ['Pizza Margherita | پیتزا مارگاریتا', 'Tomato, mozzarella and fresh basil | گوجه، موزارلا و ریحان تازه'],
  ['Kebab Koobideh | کباب کوبیده', 'Grilled koobideh with saffron rice | کوبیده زغالی با برنج زعفرانی'],
  ['Chicken Rice | چلو مرغ', 'Tender chicken with saffron rice | مرغ نرم با برنج زعفرانی'],
  ['Falafel Wrap | فلافل', 'Crispy chickpea falafel and fresh greens | فلافل ترد و سبزیجات تازه'],
  ['Mushroom Pizza | پیتزا قارچ', 'Roasted mushrooms and melted cheese | قارچ تنوری و پنیر'],
  ['Grilled Kebab | کباب گریل', 'Charcoal-grilled kebab and tomatoes | کباب زغالی و گوجه'],
  ['Caesar Salad | سالاد سزار', 'Romaine, grilled chicken and croutons | کاهو، مرغ گریل و نان برشته'],
  ['Veggie Bowl | بشقاب سبزیجات', 'Seasonal vegetables, grains and greens | سبزیجات فصل و غلات']
];
export async function seedDemo(db) {
  await db.transaction(async tx => {
    const existing = (await tx.query('SELECT id FROM restaurants LIMIT 1')).rows;
    if (existing.length) return;
    for (let i = 1; i <= 32; i++) {
      const owner = '20000000-0000-4000-8000-' + String(i).padStart(12, '0');
      const [en, fa, addressEn, addressFa] = venues[i - 1];
      const active = ![3, 12, 19, 27, 31].includes(i);
      await tx.query('INSERT INTO restaurants(id,owner_id,name,address,is_active,menu_version) VALUES($1,$2,$3,$4,$5,1)', [restaurantId(i), owner, en + ' | ' + fa, 'Tehran, ' + addressEn + ' | تهران، ' + addressFa, active ? 1 : 0]);
      for (let j = 1; j <= dishes.length; j++) {
        await tx.query('INSERT INTO foods(id,restaurant_id,name,description,price,image_url,is_available) VALUES($1,$2,$3,$4,$5,NULL,$6)', [foodId(i,j),restaurantId(i),dishes[j-1][0], dishes[j-1][1], 95000 + j*10000+i*1000, j === 8 ? 0 : 1]);
      }
    }
  });
}
export async function demoAuthenticate(req) {
  const token = req.get('authorization')?.match(/^Bearer (.+)$/)?.[1];
  return demoAccounts.get(token);
}
