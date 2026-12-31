# قراردادهای مشترک

## مالکیت و ساختار

- هر قابلیت داخل `feature/<name>/{ui,domain,data}` پیاده شود. لایه domain شامل مدل دامنه، قرارداد repository و UseCase؛ لایه data شامل منبع شبکه/Room، DTO، mapper و پیاده‌سازی Repository؛ لایه UI شامل Screen، ViewModel، UiState، Event و Effect است.
- UI از UseCase/Repository قراردادی استفاده می‌کند و مستقیماً سراغ شبکه یا Room نمی‌رود. رویداد از Compose به ViewModel و وضعیت از StateFlow به Compose (با collectAsStateWithLifecycle) منتقل شود.
- وابستگی‌ها از سازنده تزریق شوند و هر قابلیت Koin module خود را تعریف کند. اتصال ماژول‌ها و مسیرهای Navigation در نقطه مشترک با هماهنگی انجام شود.
- از Dispatcherهای io/default تعریف‌شده در coreModule برای عملیات مسدودکننده/پردازشی استفاده شود. عملیات suspend غیرمسدودکننده بی‌دلیل به dispatcher دیگر منتقل نشود.
- در تست‌ها بتوان منبع داده را با fake/test double جایگزین کرد.

## UI و طراحی

- رنگ‌ها و typography و shapes از MaterialTheme، فاصله‌ها از Spacing؛ توکن جدید در core/design تعریف شود.
- رنگ برند #7310E4، یاسی #E4D9FF و ذغالی #18181B. پالت جداگانه حالت تاریک در Theme.kt.
- متن ثابت هر صفحه در strings.xml و ترجمه فارسی در values-fa/strings.xml با کلیدهای یکتا (ترجیحاً پیشوند قابلیت). داده دریافتی از سرور مستثنا است.
- از start/end و Alignment.Start/End استفاده کنید تا RTL و LTR صحیح باشند. کنترل تنظیمات زبان و تم هنوز پیاده نشده است.
- Loading/Empty/Error/Retry و دسترس‌پذیری (توصیف آیکون‌های عملیاتی، خوانایی) در هر قابلیت بررسی شود.

## قرارداد پیشنهادی API (پیش از پیاده‌سازی نهایی شود)

- JSON + REST /api/v1؛ Base URL را بعد از آماده شدن بک‌اند مشخص کنید؛ داده ساختگی صرفاً برای تست.
- شناسه موجودیت‌ها UUID، زمان‌ها UTC و ISO 8601، مبالغ صحیح تومان (Long در Kotlin؛ BIGINT یا معادل دقیق در DB).
- فیلدهای پایه: User(id, phone, name, role)، Restaurant(id, ownerId, name, address, isActive, menuVersion)، Food(id, restaurantId, name, description, price, imageUrl, isAvailable)، Wallet(accountId, balance)، Transaction(id, accountId, requestId, amount, type, status, createdAt)، CartItem(foodId, quantity).
- نقش‌ها: CUSTOMER / DRIVER / RESTAURANT / COURIER. نقش و مالکیت از نشست معتبر سمت سرور استخراج شود؛ اتکا به نقش ارسالی از UI کافی نیست.
- Authorization: Bearer token پس از ورود؛ مدیریت توکن و انقضا توسط مسئول Auth.
- خطاها: JSON با code, message و جزئیات اختیاری؛ وضعیت HTTP معنادار؛ کدهای ثابت را در Android به منابع بومی‌شده تبدیل کنید.
- requestId یکتا برای عملیات مالی؛ retry همان درخواست همان شناسه را نگه دارد. تراکنش‌های سرور باید اتمیک باشند.
- menuVersion با هر تغییر منو به‌روز شود؛ پاسخ قدیمی نباید نسخه جدید را بازنویسی کند.
- history/cache و داده‌های وابسته به کاربر بر اساس accountId جدا شوند. تاریخچه جست‌وجو در Room؛ تنظیمات در DataStore.
- امضای endpointها، صفحه‌بندی و فرمت دقیق توکن را قبل از ادغام بین اعضا نهایی کنید. هیچ endpoint یا دیتابیس واقعی در پایه وجود ندارد.

## Git و تست

- روی شاخه قابلیت خود کار کنید؛ فایل‌های مشترک را با هماهنگی تغییر دهید.
- از commitهای کوچک و معنادار، PR و مرور کد استفاده کنید.
- شروط پذیرش هر قابلیت را از PHASE1.md بردارید؛ تست واحد و یکپارچه واقعی بنویسید.
- قبل از merge: Build، تست‌های واحد، تست‌های مرتبط UI تا سرور؛ قبل از تحویل تست چهار نقش و فیلم.
