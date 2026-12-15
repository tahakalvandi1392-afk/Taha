# پیام‌رسان رسا (RasaMessenger)

اپلیکیشن پیام‌رسان اندروید مبتنی بر **Kotlin** و **Jetpack Compose (Material 3)** با پشتیبانی کامل از زبان فارسی و چیدمان راست‌چین (**RTL**)، حالت روشن و تاریک و طراحی واکنش‌گرا برای موبایل و تبلت.

## امکانات اصلی
- **احراز هویت و حساب کاربری**: صفحه خوشامدگویی، ثبت‌نام با ایمیل یا شماره تلفن همراه با کد تأیید، ورود با ایمیل/نام کاربری/تلفن، گزینه «مرا به خاطر بسپار»، بازیابی رمز عبور، تأیید هویت دومرحله‌ای (2FA)، مدیریت نشست‌های فعال و حذف حساب.
- **پیام‌رسانی و رسانه‌ها**: گفتگوی خصوصی، گروه، کانال عمومی و خصوصی، پیام‌های ذخیره‌شده، پاسخ (Reply)، فوروارد، ویرایش و حذف پیام، واکنش با ایموجی، سنجاق پیام، جستجوی سراسری، پیش‌نمایش پیوند، نظرسنجی، ارسال زمان‌بندی‌شده، پیام صوتی، انتخاب چندتایی تصویر/ویدئو/فایل و ارسال موقعیت مکانی.
- **مدیریت قطعی اینترنت و مصرف دیتا**: صف آفلاین پیام‌ها و ارسال خودکار پس از اتصال مجدد، فشرده‌سازی تصاویر، کنترل دانلود خودکار در وای‌فای و اینترنت همراه و پاک‌سازی حافظه.
- **تماس، مخاطبان و پنل مدیریت**: تماس صوتی و تصویری با پیش‌نمایش دوربین و کنترل میکروفون، جستجوی کاربران با `@username`، درخواست دوستی، مسدودسازی، گزارش تخلف و پنل مدیریت کاربران، گزارش‌ها و گروه‌ها.

## ساختار استاندارد پروژه Android
- `app/build.gradle.kts` — تنظیمات ماژول اپلیکیشن (`applicationId`, `minSdk = 24`, `targetSdk = 36`, امضای Debug و Release)
- `gradle/libs.versions.toml` — Version Catalog وابستگی‌ها
- `app/src/main/java/com/example/` — کدهای Kotlin (لایه داده Room/DataStore، امنیت، سیستم، ViewModel و صفحات Compose)
- `app/src/main/res/` — منابع رابط کاربری، آیکون تطبیقی (Adaptive Icon)، فونت‌های محلی (`Vazirmatn`, `Plus Jakarta Sans`) و قوانین پشتیبان‌گیری
- `app/src/test/` — تست‌های واحد و Robolectric

## ساخت خروجی APK قابل نصب

### ۱. ساخت نسخه Debug APK (قابل نصب فوری برای تست)
```bash
./gradlew :app:assembleDebug
```
خروجی در مسیر زیر ساخته می‌شود:
`app/build/outputs/apk/debug/app-debug.apk`

### ۲. ساخت نسخه Release APK (امضاشده برای انتشار)
در Android Studio از منوی **Build > Generate Signed Bundle / APK...** کلید انتشار خود را انتخاب کنید، یا متغیرهای محیطی امضا را تنظیم و دستور زیر را اجرا کنید:
```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease
```
خروجی در مسیر زیر ساخته می‌شود:
`app/build/outputs/apk/release/app-release.apk`

### ۳. اجرای تست‌ها و بررسی کیفیت کد
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```
