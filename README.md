<div align="center">

<img src="./.github/assets/banner-header.svg" width="100%" alt="BuildBox" />

# BuildBox

**Build, sign, and ship Android apps from your phone.**

An open-source cloud build workspace powered by GitHub Actions. Upload a project from Android, push it to GitHub, follow the build, and download the resulting APK — no desktop setup required.

[![Latest release](https://img.shields.io/github/v/release/mohmaedeslam00116/BuildBox?display_name=tag&style=flat-square)](https://github.com/mohmaedeslam00116/BuildBox/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg?style=flat-square)](./LICENSE)
[![Android](https://img.shields.io/badge/Platform-Android-3DDC97?style=flat-square&logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)

[Download latest APK](https://github.com/mohmaedeslam00116/BuildBox/releases/latest) · [Website](https://mohmaedeslam00116.github.io/BuildBox/) · [Report a bug](https://github.com/mohmaedeslam00116/BuildBox/issues/new)

</div>

---

## Overview

BuildBox is a mobile-first build client for developers who want to work with GitHub Actions without relying on a PC. It connects directly to your GitHub account and uses your repositories and workflows as the build infrastructure.

The repository currently contains:

- **Android application** — Kotlin, Jetpack Compose, Material 3.
- **Windows desktop application** — a Compose Multiplatform desktop module.
- **Project website** — a React + Vite site published with GitHub Pages.
- **GitHub Actions workflows** — automated Android and Windows builds.

## Features

| Capability | Description |
| --- | --- |
| Project upload | Select project archives on Android and push their contents to a GitHub repository. |
| Cloud builds | Start and monitor GitHub Actions workflows and inspect build output. |
| APK delivery | Download build artifacts and published APK releases. |
| GitHub integration | Connect an account and browse repositories and branches. |
| Signing management | Generate and manage signing material, with support for GitHub Actions secrets. |
| Build history | Keep track of recent build activity on-device. |
| GitHub Pages | Publish supported web projects through the Pages workflow. |
| Desktop client | Build and run the separate Windows desktop module. |

> Feature availability depends on the project type, workflow configuration, GitHub permissions, and configured secrets. Review the workflow files before using BuildBox with a production repository.

## Download

Get the latest published Android APK from **[GitHub Releases](https://github.com/mohmaedeslam00116/BuildBox/releases/latest)**.

1. Open the latest release.
2. Download the APK asset.
3. Install it on your Android device. Android may ask you to allow installation from your browser or file manager.

For safety, download releases only from this repository.

## How it works

```mermaid
flowchart TD
    A["Android device"] --> B["Choose project archive"]
    B --> C["Push project to GitHub"]
    C --> D["GitHub Actions workflow"]
    D --> E["Gradle build"]
    E --> F["APK artifact / release"]
    F --> G["Download and install"]
```

Build execution takes place on GitHub-hosted runners. BuildBox does not provide or operate a separate build server.

## Build from source

### Requirements

- Android Studio with a compatible Android SDK
- JDK 21
- Git
- A working internet connection for Gradle dependency resolution

### Android

Clone the repository:

```bash
git clone https://github.com/mohmaedeslam00116/BuildBox.git
cd BuildBox
```

Build the Android app:

```bash
./gradlew :app:assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
```

The debug APK is generated under:

```
app/build/outputs/apk/debug/
```

### Windows desktop

The desktop client is a separate Gradle module:

```bash
./gradlew :desktop:run
```

To create a distributable package:

```bash
./gradlew :desktop:createDistributable
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

## GitHub Actions setup

The Android workflow is located at `.github/workflows/build.yml`. It runs on pushes to the configured branches and can also be started manually from the **Actions** tab.

The workflow uses GitHub-hosted Ubuntu runners, Java 21, and Gradle. It publishes the generated APK as a workflow artifact and creates a GitHub Release.

Optional repository secrets:

| Secret | Purpose |
| --- | --- |
| `SIGNING_KEY_BASE64` | Base64-encoded signing keystore used by the release workflow. |
| `OAUTH_CLIENT_ID` | OAuth client ID embedded as the public native-app client identifier. |
| `OAUTH_CLIENT_SECRET` | Optional workflow configuration value; never place a confidential client secret in a public Android app. |

To configure secrets, open **Settings → Secrets and variables → Actions** in your repository.

**Signing warning:** A keystore and its passwords are credentials. Keep production signing material private, use repository or environment secrets, and never commit a real private signing key to a public repository. If a signing key has ever been exposed, replace it and plan for the app-signature consequences before distributing updates.

## Project structure

```text
.
├── app/                    # Android application
├── desktop/                # Compose Multiplatform desktop client
├── src/                    # React website source
├── .github/workflows/      # Active GitHub Actions workflows
├── github/workflows/       # Additional workflow examples/assets
├── gradle/                 # Gradle version catalog and wrapper config
├── PRIVACY.md              # Privacy policy
├── SECURITY.md             # Security reporting policy
├── CONTRIBUTING.md         # Contribution guide
└── LICENSE                 # GPL-3.0
```

## Privacy

BuildBox is designed to communicate directly with GitHub for account, repository, workflow, and release operations. Read [PRIVACY.md](./PRIVACY.md) for the project's current data-handling statement.

## Security

Please do not report security vulnerabilities in public issues. Follow the private reporting guidance in [SECURITY.md](./SECURITY.md).

## Contributing

Bug reports, focused improvements, and documentation updates are welcome. Please read [CONTRIBUTING.md](./CONTRIBUTING.md) before opening a pull request.

## License

BuildBox is distributed under the **GNU General Public License v3.0**. See [LICENSE](./LICENSE) for the complete license text.

---

<div align="center">

**BuildBox** · Open source · Built around GitHub Actions

[Website](https://mohmaedeslam00116.github.io/BuildBox/) · [Releases](https://github.com/mohmaedeslam00116/BuildBox/releases) · [Issues](https://github.com/mohmaedeslam00116/BuildBox/issues)

</div>
