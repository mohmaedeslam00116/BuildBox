# BuildBox

**BuildBox** is a native Android application built with **Kotlin** and **Jetpack Compose** that lets you upload project archives directly from your phone, manage GitHub repositories, trigger **GitHub Actions** cloud builds, inspect full build logs, and install compiled `.apk` packages with a unified per-account signing key.

Designed with a dark-first Material 3 interface and full **Arabic (RTL)** & **English** support, BuildBox streamlines mobile-first app creation—especially for projects generated with AI coding assistants.

---

## Key Features

- **1-Tap GitHub OAuth Authentication**
  - Deep-link Web OAuth (`buildbox://oauth/callback`) with full repository & workflow permissions (`repo`, `workflow`, `user`, `read:org`, `delete_repo`), plus an optional Personal Access Token (PAT) fallback.
- **ZIP-to-GitHub Cloud Build Pipeline**
  - Pick any `.zip` project archive (including your own `.github/workflows/*.yml`) from your device, create a new **Public** or **Private** repository, push all files in a single atomic Git Data API commit, and monitor the GitHub Actions run in real time.
- **Unified Account Signing Key (`buildbox-signing-key`)**
  - Automatically generates and syncs a single 2048-bit RSA PKCS12 keystore in a private repository (`<username>/buildbox-signing-key`) on your GitHub account.
  - Injects the unified key into private project builds so app updates install smoothly over previous versions without signature conflicts.
- **Optional Pre-Build Auto Version Bump (`+0.0.1`)**
  - Toggleable option to automatically increment `versionCode` (+1) and `versionName` (+0.0.1) in `build.gradle.kts` / `build.gradle` or `pubspec.yaml` before building.
- **Remote OTA Updates via GitHub Releases**
  - Optional workflow injection to publish compiled APKs to **GitHub Releases**, plus built-in self-update checking and installation for BuildBox itself in **Settings**.
- **Repository File Browser & Full-Screen Code Editor**
  - Browse folders with breadcrumb navigation, search files, create new files, edit code in an LTR full-screen editor (with Copy, Paste & Replace, Undo, and line/character counters), delete individual files/folders, multi-select batch delete, or clear an entire branch in one atomic commit.
  - Toggle repository visibility (**Public / Private**) directly from the Projects list or Project Details header.
- **Real-Time Build Monitoring & Full Failure Logs**
  - Step-by-step GitHub Actions job status, run history, rerun/cancel controls, local build notifications, and full expandable/copyable raw runner logs on failure.
- **Interactive APK Installer & Permissions Sheet**
  - Live download progress, automatic runtime checks for `REQUEST_INSTALL_PACKAGES` and `POST_NOTIFICATIONS` with one-tap Settings redirect and `ON_RESUME` auto-refresh, plus APK **Install**, **Share**, and **Save to Device** actions.

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Architecture**: MVVM (`AndroidViewModel`, `StateFlow`, `Coroutines`)
- **Networking**: Retrofit 2, OkHttp 4, Moshi
- **Persistence**: Room Database, DataStore Preferences
- **Media**: Coil Compose
- **CI/CD**: GitHub Actions (Java 21, Android SDK, Gradle 9.3.1)

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Navigation graph, OAuth deep-link handler & install sheet
├── data/
│   ├── keystore/KeystoreGenerator.kt # PKCS12 keystore & SHA-256 fingerprint generator
│   ├── local/                        # Room entities, DAOs, PreferencesManager, Crypto
│   ├── model/DomainModels.kt         # Core domain & UI models
│   └── remote/GitHubApiService.kt    # GitHub REST, OAuth, Git Data & Releases APIs
│   └── repository/BuildBoxRepository.kt # Repo sync, ZIP upload, logs, releases & unified key
└── ui/
    ├── BuildBoxViewModel.kt          # App state & GitHub orchestration
    ├── components/                   # Reusable cards, bottom bar & APK install/permissions sheet
    ├── screens/                      # Connect, Home, Projects, ProjectDetails, Keystore, Settings
    └── theme/                        # Material 3 dark/light color tokens & typography
```

---

## Building from Source

### Prerequisites
- Android Studio (or Gradle 9.3.1+ with JDK 21)
- Android SDK (`compileSdk 36`, `minSdk 24`)
- A GitHub OAuth App with callback URL `buildbox://oauth/callback`

### Configuration
Set your GitHub OAuth credentials as environment variables (or GitHub Actions Secrets):

```bash
export GITHUB_OAUTH_CLIENT_ID="your_client_id"
export GITHUB_OAUTH_CLIENT_SECRET="your_client_secret"
```

### Build Debug APK

```bash
./gradlew :app:assembleDebug --no-daemon --stacktrace
```

---

## License

This project is open source. You can customize or distribute it according to the repository license.
