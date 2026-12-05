# أذان — Android source project

مشروع Android أصلي بلغة Kotlin يعرض مواقيت الفجر والشروق والظهر والعصر والمغرب والعشاء، ويتيح اختيار مدينة من قائمة مدن جزائرية، ويبرمج إشعارات عند دخول أوقات الصلوات.

## فتح وبناء المشروع
1. ثبّت Android Studio حديثاً مع Android SDK 35 وJDK 17.
2. فك ضغط `ADHAN_APP.zip` وافتح مجلد `ADHAN_APP` في Android Studio.
3. انتظر Gradle Sync مع اتصال بالإنترنت لتنزيل المكتبات.
4. اختر Build > Build Bundle(s) / APK(s) > Build APK(s).

## إعدادات حالية
- اللغة: العربية واتجاه RTL.
- المدينة الافتراضية: تلاغمة، ولاية ميلة.
- طريقة الحساب: Muslim World League.
- المذهب: Shafi.
- الحد الأدنى: Android 6.0 (API 23).

## ملاحظات مهمة
- هذا مشروع مصدر قابل للفتح والبناء، وليس APK جاهزاً.
- لا يحتوي حالياً على ملفات صوت أذان أو تشغيل صوتي؛ التنبيه إشعار نصي عند دخول الوقت.
- المدن المعروضة قائمة أولية؛ اختر أقرب مدينة لك. يمكن إضافة GPS واختيار طرق حساب ومذاهب متعددة لاحقاً.
- أذونات الإشعارات والمنبه الدقيق تخضع لإعدادات وإصدارات Android. قد يلزم السماح للمنبهات الدقيقة من إعدادات النظام لضمان توقيت أدق.
- تم تجهيز ملفات المشروع بنيوياً، لكن لم يُنفذ Gradle build في بيئة الإنشاء؛ لذلك يجب إجراء Sync وبناء تجريبي في Android Studio قبل النشر.

## Build APK (included build configuration)

This project includes a GitHub Actions workflow at `.github/workflows/android-build.yml`.

### Build on GitHub (no Android Studio required on your phone)
1. Upload the complete `ADHAN_APP` folder to a GitHub repository.
2. Open the repository's **Actions** tab.
3. Select **Android APK Build** and press **Run workflow** (or push to `main` / `master`).
4. When the workflow succeeds, open its run and download the `adhan-app-debug-apk` artifact. It contains `app-debug.apk`.

### Build on a computer
Requirements: JDK 17 and Gradle 8.9. From the project root run:

```bash
./scripts/build-debug-apk.sh
```

The generated APK will be at:
`app/build/outputs/apk/debug/app-debug.apk`

Note: the workflow builds a debug APK. It does not create a signed release APK for publishing to Google Play.
