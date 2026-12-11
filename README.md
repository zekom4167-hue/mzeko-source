# MZEKO — الكود المصدري

تطبيق أندرويد بيعرض موقع «أدوات المبرمج» جوه التطبيق نفسه من غير متصفح خارجي، ومعاه نسخة من المحتوى محفوظة على الجهاز عشان يفتح من أول مرة، وزر تحديث بينزّل أحدث نسخة من الموقع.

المالك والمطوّر: محمد ماجد مصطفى.

## المجلدات

- `app/AndroidManifest.xml` — بيانات التطبيق: package `com.mohamed.mzeko`، versionCode 7، versionName 5.0، أقل إصدار أندرويد 24، صلاحية الإنترنت، وسمة الشاشة.
- `app/src/com/mohamed/mzeko/MainActivity.java` — كل كود التطبيق (جافا، ملف واحد):
  - الـWebView وإعداداته (جافاسكريبت، تخزين محلي، منع الوصول للملفات من صفحات الويب).
  - شاشة البداية بالأيقونة.
  - فتح أي لينك خارجي في تطبيق تاني بدل ما يفتح جوه التطبيق.
  - استرجاع آخر صفحة وموضع السكرول لما المستخدم يرجع للتطبيق.
  - صفحة الخطأ لما مفيش نت.
  - `startSync` / `doSync`: بينزّل `content.json` من الموقع، يقارن رقم النسخة، ينزّل الملفات اللي اتغيّرت، ويتحقق من بصمة SHA-256 لكل ملف قبل ما يستبدله، وبعدين يضيف لينك «تحديث المحتوى» في الصفحة الرئيسية.
- `app/res/` — أيقونة التطبيق (`mipmap-*` بخمس دقات) وستايل الشاشة (`values/styles.xml`).
- `app/assets/site/` — نسخة الموقع المدمجة جوه التطبيق: 222 صفحة أداة عربية + صفحات المقارنة + `content.json` (قائمة الملفات وبصمة كل ملف) + `videos/` فيه 7 فيديوهات قصيرة.
- `design/icon.png` — الأيقونة الأصلية بدقة عالية.
- `build/build.sh` — خطوات البناء بالأدوات اللي التطبيق اتبنى بيها.

## علاقة التطبيق بموقع أدوات المبرمج

موقع أدوات المبرمج ليه مستودع لوحده: https://github.com/zekom4167-hue/programmer-tools

المجلد `app/assets/site/` هنا هو محتوى الموقع مدمج جوه التطبيق (نفس الصفحات، مش كود تاني)، والسبب إن التطبيق يفتح أول مرة بدون إنترنت. النسخة المدمجة دي هي لقطة من 3 ديسمبر 2026 (`content.json` version `20261203-0023`، 228 ملف)، والموقع كمّل بعده. التطبيق بيحدّث نفسه بعد كده من الموقع نفسه عن طريق `content.json`، يعني أحدث نسخة من المحتوى دايمًا في مستودع الموقع مش هنا.

## طريقة البناء

التطبيق مش مشروع Gradle. اتبنى بأدوات Android SDK مباشرة (build-tools + platform android-33) بالترتيب ده:

```bash
# 1) الموارد
aapt2 compile --dir app/res -o res.zip
aapt2 link -o base.apk -I "$ANDROID_JAR" \
  --manifest app/AndroidManifest.xml -R res.zip --java app/gen -A app/assets

# 2) جافا
javac -source 8 -target 8 -cp "$ANDROID_JAR" -d app/out \
  $(find app/gen app/src -name '*.java')

# 3) dex
d8 --lib "$ANDROID_JAR" --output app/ $(find app/out -name '*.class')
zip -j base.apk app/classes.dex

# 4) محاذاة وتوقيع
zipalign -f 4 base.apk aligned.apk
apksigner sign --ks "$MZ_KEYSTORE" --ks-pass env:MZ_STORE_PASS \
  --ks-key-alias "$MZ_KEY_ALIAS" --key-pass env:MZ_KEY_PASS \
  --out Mzeko.apk aligned.apk
```

`ANDROID_JAR` هو `platforms/android-33/android.jar`.

## المفاتيح والتوقيع

مفيش أي keystore ولا كلمة سر ولا مفتاح API في المستودع. التوقيع بياخد المسار وكلمات السر من متغيرات بيئة (`MZ_KEYSTORE`, `MZ_STORE_PASS`, `MZ_KEY_ALIAS`, `MZ_KEY_PASS`)، والمفتاح الأصلي محفوظ بره المستودع عند المالك.

## ملاحظات

- التطبيق نفسه مش بيخزّن حاجة على سيرفر: المحتوى بيتحمّل من موقع أدوات المبرمج، والملفات بتتحفظ على جهاز المستخدم بس.
- الصفحات بتتكلم عن أدوات برمجة مفتوحة المصدر مملوكة لشركاتها وأصحابها؛ الشرح العربي والتجميع والترتيب من عمل محمد ماجد.
- © 2026 محمد ماجد مصطفى — كل الحقوق محفوظة. راجع `LICENSE`.
