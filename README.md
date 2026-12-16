# اپلیکیشن فال حافظ (FalHafez)

اپلیکیشن اندرویدی فال حافظ با Kotlin و Jetpack Compose شامل دیوان کامل ۴۹۵ غزل (۴۰۷۹ بیت)، تعبیرهای بازبینی‌شده، پیشنهاد نیت آفلاین، پخش و دانلود صوت خوانش غزل‌ها و پشتیبانی اختیاری از کلید Gemini در تنظیمات برنامه.

---

## ساخت خودکار APK با GitHub Actions (بدون نیاز به Android Studio)

این مخزن دارای Workflow آماده در مسیر `.github/workflows/build-apk.yml` است.

### روش اجرا و دانلود فایل `app-debug.apk`
1. وارد مخزن GitHub خود شوید و تب **Actions** را باز کنید.
2. از ستون سمت چپ، گزینه **Build Android APK** را انتخاب کنید.
3. روی دکمه **Run workflow** کلیک کرده و شاخه `main` (یا `master`) را تأیید و اجرا کنید.
   - همچنین با هر **Push** روی شاخه `main` یا `master`، بیلد به‌صورت خودکار اجرا می‌شود.
4. پس از سبز شدن تیک اجرا، وارد صفحه همان Run شوید.
5. در بخش پایین صفحه (**Artifacts**)، فایل **`app-debug.apk`** را دانلود کنید و فایل `.apk` داخل آرشیو را روی گوشی نصب نمایید.

---

## مشخصات فنی پروژه

| بخش | مقدار |
| --- | --- |
| `applicationId` | `com.aistudio.falhafez.krmzpq` |
| `namespace` | `com.example` |
| `versionCode` / `versionName` | `2` / `1.1` |
| `minSdk` / `targetSdk` | `24` / `36` |
| `compileSdk` | `36.1` (`android-36.1`, `build-tools;36.0.0`) |
| JDK موردنیاز | **JDK 21 (Temurin)** |
| Gradle / AGP | Gradle `9.3.1` / AGP `9.1.1` / Kotlin `2.4.21` |
| دیتاست اصلی | `app/src/main/assets/hafez_divan_all.json` (۴۹۵ غزل، ۴۰۷۹ بیت) |

---

## تنظیمات امضای APK و آپدیت بدون حذف اطلاعات

- خروجی پیش‌فرض بیلد (`assembleDebug`) با کلید `debug.keystore` امضا می‌شود که در اجرای GitHub Actions به‌صورت خودکار از یکی از دو مسیر زیر ساخته می‌شود:
  1. اگر Secret با نام **`DEBUG_KEYSTORE_BASE64`** در `Settings -> Secrets and variables -> Actions` تعریف کرده باشید، همان کلید استفاده می‌شود.
  2. در غیر این صورت، به‌صورت خودکار از فایل `debug.keystore.base64` موجود در ریشه مخزن استفاده می‌شود تا بیلد بلافاصله کار کند.
- **نکته مهم درباره خطای `Incompatible update`:**
  - اگر نسخه فعلی روی گوشی شما دقیقاً با همین `debug.keystore.base64` امضا شده باشد (و `versionCode <= 2` باشد)، APK جدید مستقیماً روی نسخه قبلی نصب (آپدیت) می‌شود.
  - اگر نسخه روی گوشی با کلید دیگری (مثلاً کامپیوتر شخصی یا اکانت دیگر) ساخته شده باشد، تا زمانی که فایل Base64 همان کلید قبلی را در Secret با نام `DEBUG_KEYSTORE_BASE64` قرار ندهید، اندروید اجازه آپدیت مستقیم بدون حذف نسخه قبلی را نمی‌دهد.
  - برای حفظ فایل‌های صوتی دانلودشده و تنظیمات/علاقه‌مندی‌ها، مستقیماً داخل **تنظیمات برنامه -> پشتیبان‌گیری و بازیابی برنامه** می‌توانید از همهٔ صوت‌ها و تنظیمات در یک پوشهٔ دلخواه پشتیبان بگیرید و در نسخهٔ جدید یا گوشی دیگر بازیابی کنید (یا از اسکریپت‌های `scripts/update_app_keep_audio.bat` و `scripts/update_app_keep_audio.sh` با ADB استفاده کنید).

### Secretهای اختیاری GitHub Actions
- `DEBUG_KEYSTORE_BASE64`: (اختیاری) رشته Base64 فایل `debug.keystore` قبلی شما برای هم‌امضاسازی آپدیت‌ها.
- `GEMINI_API_KEY`: (اختیاری) در صورت تمایل به تزریق کلید پیش‌فرض از طریق فایل `.env` در زمان بیلد.

---

## بیلد محلی (در صورت نیاز)

```bash
# لینوکس / مک
chmod +x gradlew
./gradlew :app:testDebugUnitTest :app:assembleDebug

# ویندوز
gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

خروجی نهایی APK در مسیر زیر ایجاد می‌شود:

```text
app/build/outputs/apk/debug/app-debug.apk
```
