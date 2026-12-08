<div align="center">

<!-- Animated / Dynamic Header -->
<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0B0C0E,50:111317,100:06281A&height=210&section=header&text=BuildBox&fontSize=58&fontColor=3DDC97&fontAlignY=38&desc=Compile,%20Sign%20%26%20Ship%20Android%20APKs%20and%20Websites%20from%20Your%20Pocket&descAlignY=62&descSize=16&descColor=94A3B8" width="100%" alt="BuildBox Banner" />

<h3>برمج، وقّع، وانشر تطبيقات أندرويد ومواقع GitHub Pages مباشرة من هاتفك</h3>

<p>
  <a href="https://github.com/mohmaedeslam00116/Buildbox/releases/latest">
    <img src="https://img.shields.io/github/v/release/mohmaedeslam00116/Buildbox?style=for-the-badge&logo=android&logoColor=06281A&color=3DDC97&labelColor=111317&label=Latest%20APK" alt="Latest Release" />
  </a>
  <a href="https://github.com/mohmaedeslam00116/Buildbox/releases">
    <img src="https://img.shields.io/github/downloads/mohmaedeslam00116/Buildbox/total?style=for-the-badge&logo=github&color=60A5FA&labelColor=111317&label=Downloads" alt="Downloads" />
  </a>
  <a href="https://github.com/mohmaedeslam00116/Buildbox/stargazers">
    <img src="https://img.shields.io/github/stars/mohmaedeslam00116/Buildbox?style=for-the-badge&color=FBBF24&labelColor=111317" alt="Stars" />
  </a>
  <a href="./LICENSE">
    <img src="https://img.shields.io/badge/License-GPLv3-60A5FA?style=for-the-badge&labelColor=111317" alt="License: GPL v3" />
  </a>
  <a href="https://mohmaedeslam00116.github.io/Buildbox/">
    <img src="https://img.shields.io/badge/Website-Live-3DDC97?style=for-the-badge&logo=googlechrome&logoColor=3DDC97&labelColor=111317" alt="Official Website" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0%2B-7F52FF?style=flat-square&logo=kotlin&logoColor=white&labelColor=16181D" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-3DDC97?style=flat-square&logo=jetpackcompose&logoColor=3DDC97&labelColor=16181D" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-60A5FA?style=flat-square&logo=githubactions&logoColor=60A5FA&labelColor=16181D" alt="GitHub Actions" />
  <img src="https://img.shields.io/badge/UI-Arabic%20RTL%20%2B%20EN-F1F5F9?style=flat-square&labelColor=16181D" alt="Arabic RTL + English" />
</p>

<p>
  <a href="https://mohmaedeslam00116.github.io/Buildbox/"><strong>🌐 الموقع الرسمي</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/mohmaedeslam00116/Buildbox/releases/latest"><strong>📥 تنزيل أحدث APK</strong></a>
  &nbsp;·&nbsp;
  <a href="#-architecture--pipeline"><strong>⚙️ مسار التنفيذ</strong></a>
  &nbsp;·&nbsp;
  <a href="#-setup--github-secrets"><strong>🔐 إعداد الأسرار</strong></a>
</p>

</div>

---

## ✨ ما هو BuildBox؟

**BuildBox** هو تطبيق أندرويد أصلي مكتوب بلغة **Kotlin** وواجهة **Jetpack Compose** يتيح لك تحويل هاتفك إلى بيئة بناء ونشر سحابية متكاملة:
ارفع ملف مشروعك المضغوط (`.zip`) أو صفحة HTML مباشرة من الهاتف إلى GitHub، ليتولى **GitHub Actions** ترجمة الكود وبناء ملف **APK موقّع** أو نشر موقعك على **GitHub Pages**—دون الحاجة إلى حاسوب.

> صُمّم التطبيق بواجهة داكنة مريحة (`BuildBox Signal Dark`) ودعم كامل للغة **العربية (RTL)** و**الإنجليزية**، ليكون رفيقاً عملياً للمشاريع المبنية بالهاتف أو بمساعدة أدوات الذكاء الاصطناعي.

---

## 🚀 المميزات الرئيسية

| القسم | القدرات الأساسية |
| :--- | :--- |
| **🔐 مصادقة GitHub** | تسجيل دخول بضغطة واحدة عبر Web OAuth (`buildbox://oauth/callback`) مع خيار بديل عبر Personal Access Token (PAT). |
| **📦 رفع المشاريع (ZIP)** | استيراد أرشيف `.zip` من الهاتف، تنظيف المجلدات المتداخلة تلقائياً، ورفع جميع الملفات في Commit ذري واحد عبر Git Data API. |
| **🔑 التوقيع الموحّد** | إنشاء ومزامنة مفتاح `buildbox-signing-key` (RSA-2048 PKCS12) في مستودع خاص بحسابك، مع نسخ Base64 بضغطة واحدة لأسرار المستودعات العامة. |
| **🌐 نشر GitHub Pages** | تبويب مخصص (**المواقع**) لنشر ملفات `.zip` أو `.html` (Static HTML / React + Vite) على فرع `gh-pages` معزول دون تحفيز بناء الأندرويد. |
| **🔄 التحديث التلقائي (OTA)** | فحص تلقائي لإصدارات **GitHub Releases** وإرسال إشعار فوري للمستخدم عند توفر تحديث جديد للتطبيق مع التثبيت المباشر. |
| **📝 مستعرض ومحرّر الأكواد** | تصفح مجلدات المستودع، البحث، إنشاء ملفات، تعديل الكود في محرر LTR كامل الشاشة، وحذف ملفات فردية أو جماعية أو تفريغ الفرع. |
| **📊 مراقبة البناء والسجلات** | متابعة حية لكل خطوة في GitHub Actions، إعادة التشغيل أو الإلغاء، وإشعارات عند النجاح أو الفشل مع عرض كامل لسجل الأخطاء ونسخه. |

---

## ⚙️ Architecture & Pipeline

```mermaid
flowchart LR
    A["📱 الهاتف<br/>ZIP / HTML"] -->|"Git Data API<br/>Atomic Tree & Commit"| B["🐙 GitHub Repo<br/>main / gh-pages"]
    B -->|"on: push<br/>(منع التشغيل المزدوج)"| C{"⚙️ GitHub Actions"}
    C -->|"Android / Flutter"| D["🔨 Gradle + Keystore<br/>Debug / Release APK"]
    C -->|"Static / Vite / React"| E["🌐 GitHub Pages<br/>mohmaedeslam00116.github.io"]
    D -->|"GitHub Releases / Artifacts"| F["📲 تثبيت مباشر + إشعار تحديث"]
```

<details>
<summary><strong>🔍 اضغط هنا لعرض آلية التوقيع الموحّد (Unified Signing Key)</strong></summary>

1. عند أول استخدام، ينشئ التطبيق مفتاح توقيع موحّد (RSA 2048-bit PKCS12) ويحفظه في مستودع **خاص** داخل حسابك باسم `<username>/buildbox-signing-key`.
2. في المستودعات الخاصة، يقرأ الـ Workflow المفتاح مباشرة أثناء البناء حتى تثبت التحديثات فوق النسخة السابقة بسلاسة دون خطأ تعارض التوقيع (`App not installed as package appears to be invalid / conflicts with existing package`).
3. في المستودعات العامة، يمكنك نسخ المفتاح بصيغة Base64 بضغطة واحدة من شاشة إدارة المفاتيح وإضافته كـ Secret باسم `SIGNING_KEY_BASE64`.

</details>

---

## 🛠 Tech Stack

| الطبقة | التقنيات المستخدمة |
| :--- | :--- |
| **اللغة والواجهة** | Kotlin · Jetpack Compose · Material 3 · Navigation Compose |
| **البنية المعمارية** | MVVM (`AndroidViewModel` · `StateFlow` · Kotlin Coroutines) |
| **الشبكات والـ API** | Retrofit 2 · OkHttp 4 · Moshi |
| **التخزين المحلي** | Room Database · Jetpack DataStore |
| **الوسائط والأمان** | Coil Compose · Android Keystore / FileProvider · `POST_NOTIFICATIONS` |
| **البناء السحابي** | GitHub Actions · Java 21 (Temurin) · Android SDK · Gradle 9.3.1 |

---

## 🔐 Setup & GitHub Secrets

إذا قمت بعمل **Fork** للمشروع لبناء نسختك الخاصة عبر GitHub Actions، أضف الأسرار التالية في مستودعك تحت **Settings → Secrets and variables → Actions**:

<details>
<summary><strong>📋 قائمة الأسرار المطلوبة في GitHub Secrets</strong></summary>

| اسم السر (Secret) | الوصف | إلزامي؟ |
| :--- | :--- | :--- |
| `OAUTH_CLIENT_ID` | معرّف تطبيق GitHub OAuth الخاص بك لتسجيل الدخول عبر `buildbox://oauth/callback` | اختياري (يمكن استخدام PAT بدلاً منه) |
| `OAUTH_CLIENT_SECRET` | المفتاح السري لتطبيق GitHub OAuth | اختياري |
| `SIGNING_KEY_BASE64` | مفتاح التوقيع بصيغة Base64 لتوقيع الإصدارات بمفتاح ثابت يمنع تعارض التثبيت | موصى به بشدة |

</details>

<details>
<summary><strong>🤖 برومبت جاهز لتجهيز مشاريع متوافقة مع BuildBox</strong></summary>

```text
Build a complete, self-contained Android Jetpack Compose (Kotlin) project packaged as a .zip archive ready for BuildBox cloud builds:
- Target compileSdk 35, minSdk 26, Java 21, Gradle 9.x
- Include gradle/wrapper/* and a valid .github/workflows/build.yml triggered on push to main/master
- Keep all dependencies stable and verify all imports and package names before zipping.
```

</details>

---

## 📦 التثبيت السريع

1. حمّل أحدث ملف APK من [**صفحة الإصدارات (Releases)**](https://github.com/mohmaedeslam00116/Buildbox/releases/latest).
2. فعّل خيار **التثبيت من مصادر غير معروفة** عند الطلب على جهاز أندرويد.
3. سجّل الدخول بحسابك على GitHub، ارفع ملف `.zip`، وتابع البناء حتى التثبيت!

---


---

## 📜 الترخيص والخصوصية

- **الترخيص:** هذا المشروع مفتوح المصدر وموزّع بموجب رخصة [**GNU General Public License v3.0 (GPL-3.0)**](./LICENSE) — أي نسخة معدّلة أو مشتقة منه يجب أن تبقى مفتوحة المصدر تحت نفس الترخيص.
- **الخصوصية:** لا يجمع التطبيق أي بيانات ولا يستخدم خوادم تتبع؛ راجع ملف [**سياسة الخصوصية (PRIVACY.md)**](./PRIVACY.md) للتفاصيل الكاملة.

<div align="center">
  <sub>صُنع بـ ❤️ للمطورين على الهاتف · <a href="https://mohmaedeslam00116.github.io/Buildbox/">الموقع الرسمي</a> · <a href="https://github.com/mohmaedeslam00116/Buildbox/issues">الإبلاغ عن مشكلة</a></sub>
</div>
