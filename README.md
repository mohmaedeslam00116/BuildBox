# BuildBox

تطبيق أندرويد (Kotlin + Jetpack Compose) لبناء تطبيقات أندرويد من الهاتف عبر GitHub Actions.

## البناء
- ارفع المشروع إلى GitHub، وسيعمل `.github/workflows/build.yml` تلقائيًا عند كل push أو يدويًا من تبويب Actions.
- بعد انتهاء البناء نزّل `BuildBox-debug-apk` من قسم Artifacts.
