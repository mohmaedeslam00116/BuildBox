# Contributing

Thank you for considering a contribution to BuildBox.

## Before you start

- Search existing issues and pull requests to avoid duplicate work.
- For a significant change, open an issue first to discuss the scope.
- Keep changes focused and avoid unrelated formatting or refactoring.

## Development setup

- JDK 21
- Gradle 9.3.1 installed and available on PATH
- Android Studio and a compatible Android SDK for the Android module
- Git
- Windows for validating the Windows desktop package

Clone the project:

```bash
git clone https://github.com/mohmaedeslam00116/BuildBox.git
cd BuildBox
```

## Validation

Run the Android unit tests:

```bash
gradle :app:testDebugUnitTest
```

Build the Android debug APK:

```bash
gradle :app:assembleDebug
```

Run the website checks/build:

```bash
npm install
npm run build
```

Use the same `gradle` commands in PowerShell; this repository does not currently include the Gradle Wrapper.

If you cannot run a check locally, say so clearly in your pull request.

## Pull request guidelines

- Explain the problem and why the change is needed.
- Describe the implementation and any user-visible behavior changes.
- Include screenshots for UI changes where practical.
- Add or update tests for behavior changes.
- Update documentation when setup, permissions, workflows, or user-facing behavior changes.
- Never commit credentials, keystores, generated APKs, local configuration, or personal data.

## Commit messages

Use short, descriptive messages, for example:

- `fix: handle expired GitHub tokens`
- `feat: add build log filtering`
- `docs: clarify signing setup`

## License

By contributing, you agree that your contributions are provided under the repository's GNU General Public License v3.0.
