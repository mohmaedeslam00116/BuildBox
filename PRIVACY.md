# سياسة الخصوصية — BuildBox Privacy Policy

**آخر تحديث / Last Updated:** 2026-12-08  
**المستودع الرسمي / Repository:** [mohmaedeslam00116/Buildbox](https://github.com/mohmaedeslam00116/Buildbox)

---

## العربية

تطبيق **BuildBox** هو تطبيق مفتوح المصدر مرخّص بموجب **GNU GPL v3**. صُمّم التطبيق ليعمل بالكامل بين جهازك وحسابك الشخصي على **GitHub** دون أي خوادم وسيطة تابعة لمطوّر التطبيق.

### 1. البيانات التي يتعامل معها التطبيق
- **رمز الدخول إلى GitHub (OAuth Token / PAT):** يُستخدم فقط للوصول إلى مستودعاتك وتشغيل مهام GitHub Actions ورفع الملفات بناءً على طلبك، ويُخزَّن محلياً على جهازك فقط.
- **ملفات المشاريع المضغوطة (ZIP / HTML):** تُقرأ من جهازك وتُرفع مباشرة إلى مستودعاتك على GitHub عبر واجهة `api.github.com` دون المرور بأي خادم خارجي.
- **مفتاح التوقيع الموحّد (`buildbox-signing-key`):** يُنشأ على جهازك ويُحفظ في مستودع **خاص (Private)** داخل حسابك الشخصي على GitHub فقط، ولا يملك مطوّر التطبيق أي صلاحية للوصول إليه.
- **البيانات المحلية:** سجل المشاريع وحالات البناء وتفضيلات الواجهة تُحفظ محلياً في قاعدة بيانات التطبيق (`Room` و`DataStore`).

### 2. جمع البيانات والتحليلات
- **لا توجد خوادم تتبّع:** التطبيق لا يجمع أي تحليلات استخدام، ولا يرسل تقارير أعطال تلقائية، ولا يحتوي على إعلانات أو أدوات تتبّع خارجية.
- **التحقق من التحديثات:** قد يتواصل التطبيق مع واجهة GitHub العامة (`api.github.com/repos/mohmaedeslam00116/Buildbox/releases/latest`) للتحقق من وجود إصدار أحدث للتطبيق.

### 3. أذونات أندرويد المستخدمة
| الإذن | الغرض من استخدامه |
| :--- | :--- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | الاتصال بواجهة GitHub API وتحميل حزم APK وإرسال ملفات المشاريع. |
| `REQUEST_INSTALL_PACKAGES` | تثبيت ملفات APK التي قمت ببنائها أو تحديث التطبيق نفسه بموافقتك. |
| `POST_NOTIFICATIONS` | تنبيهك عند اكتمال أو فشل البناء أو توفر تحديث جديد للتطبيق. |

### 4. حقوقك والتحكم ببياناتك
يمكنك في أي وقت تسجيل الخروج لمسح رمز الدخول من الجهاز، أو حذف المستودع الخاص `buildbox-signing-key` من حسابك على GitHub، أو إلغاء صلاحيات تطبيق OAuth من إعدادات حسابك في GitHub.

---

## English

**BuildBox** is an open-source Android application licensed under the **GNU General Public License v3.0 (GPL-3.0)**. It operates directly between your Android device and your personal **GitHub** account with **no developer-operated backend servers**.

1. **GitHub Credentials (OAuth / PAT):** Stored locally on your device and used strictly to communicate directly with `api.github.com` on your behalf.
2. **Project Archives & Signing Keys:** Your `.zip`/`.html` files and unified signing keystore (`<username>/buildbox-signing-key`, private repo) stay under your sole control. The developer has zero access to your code, tokens, or keys.
3. **No Analytics or Ads:** BuildBox includes no third-party tracking, telemetry, or advertising SDKs. Public release checks only query GitHub Releases.
4. **Android Permissions:** `INTERNET` and `ACCESS_NETWORK_STATE` (GitHub API & APK downloads), `REQUEST_INSTALL_PACKAGES` (user-initiated APK installation), and `POST_NOTIFICATIONS` (build & release alerts).
5. **Contact:** For privacy questions or security reports, please open an issue on [GitHub Issues](https://github.com/mohmaedeslam00116/Buildbox/issues).
