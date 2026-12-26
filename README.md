# AutoLink

نسخه آزمایشی لانچر فارسی برای Samsung Galaxy S20 FE، اندروید ۱۳، اتصال USB به Android Auto 18.2.

این مخزن شامل دو خروجی متفاوت است:
- **AutoLink Mirror**: لانچر اختصاصی با موتور میرور متن‌باز Fermata v2.0.3. جهت آزمایش در زمان توقف خودرو. نیاز به دسترسی ضبط صفحه و، فقط برای کنترل لمس، Accessibility با رضایت کاربر دارد. نصب بدون روت هدف طراحی است؛ پذیرش برنامه توسط Android Auto و اجرای واقعی روی خودرو هنوز نیاز به آزمایش فیزیکی دارد.
- **AutoLink Launcher**: نسخه مستقل لانچر گوشی، بدون موتور میرور، برای آزمایش رابط و فهرست برنامه‌ها.

به بخش Actions مراجعه کنید تا APKهای آزمایشی را پس از موفقیت فرایند ساخت دریافت کنید. APK میرور arm64 برای S20 FE هدف قرار داده شده است.
کد رابط، وصله‌های موتور و اطلاعات بازتولید در همین مخزن موجود است. موتور پایه Fermata تحت GPL-3.0 است و جزئیات آن در integration/UPSTREAM.md درج شده است.

## Safety
Only use the mirroring feature when the vehicle is parked. Android Auto may block sideloaded projection apps, and protected Android surfaces cannot be guaranteed to mirror. No claim of head-unit compatibility is made until a physical test succeeds.

## AutoLink Hub 0.2

ترکیب موتور میرور Fermata با داشبورد مستقل AutoLink، الهام‌گرفته از دسته‌های عملکردی OSHub. دکمه‌های پلیر کامل، پخش فایل، پخش لینک مستقیم و مرور وب اضافه شده‌اند. هیچ کانال یا رسانه‌ای همراه برنامه نیست. لینک‌ها و فایل‌ها فقط با انتخاب کاربر باز می‌شوند. نسخه نسخه‌های 0.2 از بسته‌های آزمایشی 0.1 جدا هستند.
