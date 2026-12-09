package com.example.data.workflow

import com.example.data.local.ProjectEntity
import com.example.data.model.BuildOutputType
import com.example.data.model.ProjectFramework

object WorkflowYamlGenerator {
    fun generate(project: ProjectEntity): String {
        val slug = project.name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "buildbox-app" }
        val artifactSuffix = when (project.buildType) {
            BuildOutputType.DEBUG_APK -> "debug-apk"
            BuildOutputType.RELEASE_APK -> "release-apk"
            BuildOutputType.RELEASE_AAB -> "release-aab"
            BuildOutputType.WINDOWS_APP -> "windows-x64"
        }
        val cleanSdk = project.sdkVersion.substringBefore(" ").trim().ifEmpty { "3.24.3" }
        val envBlock = if (project.envVars.isNotBlank()) {
            val pairs = project.envVars.split(",").mapNotNull { entry ->
                val parts = entry.split("=", limit = 2)
                if (parts.size == 2) "          ${parts[0].trim()}: \"${parts[1].trim()}\"" else null
            }
            if (pairs.isNotEmpty()) "\n        env:\n" + pairs.joinToString("\n") else ""
        } else {
            ""
        }

        val triggerBlock = if (project.autoBuildOnPush) {
            """
            |on:
            |  push:
            |    branches: [ "${project.branch}" ]
            |  workflow_dispatch:
            """.trimMargin()
        } else {
            """
            |on:
            |  workflow_dispatch:
            """.trimMargin()
        }

        return when (project.framework) {
            ProjectFramework.FLUTTER -> {
                if (project.buildType == BuildOutputType.WINDOWS_APP) {
                    return """
                    |name: Build Windows App
                    |
                    |$triggerBlock
                    |
                    |jobs:
                    |  build-windows:
                    |    runs-on: windows-latest
                    |    timeout-minutes: 45
                    |    steps:
                    |      - uses: actions/checkout@v4
                    |      - uses: subosito/flutter-action@v2
                    |        with:
                    |          channel: "stable"
                    |      - name: Enable Windows Desktop & Clean Tests
                    |        shell: pwsh
                    |        run: |
                    |          flutter config --enable-windows-desktop
                    |          flutter create --platforms=windows .
                    |          if (Test-Path test) { Remove-Item -Recurse -Force test }
                    |      - run: flutter pub get
                    |      - run: flutter build windows --release$envBlock
                    |      - uses: actions/upload-artifact@v4
                    |        with:
                    |          name: $slug-windows-x64
                    |          path: build/windows/x64/runner/Release/**
                    |          if-no-files-found: error
                    """.trimMargin()
                }
                val buildCmd = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> "flutter build apk --debug"
                    BuildOutputType.RELEASE_APK -> "flutter build apk --release"
                    BuildOutputType.RELEASE_AAB -> "flutter build appbundle --release"
                    BuildOutputType.WINDOWS_APP -> "flutter build windows --release"
                }
                val outputPath = when (project.buildType) {
                    BuildOutputType.RELEASE_AAB -> "build/app/outputs/bundle/release/*.aab"
                    BuildOutputType.WINDOWS_APP -> "build/windows/x64/runner/Release/**"
                    else -> "build/app/outputs/flutter-apk/*.apk"
                }
                """
                |name: Build APK
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    timeout-minutes: 40
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: actions/setup-java@v4
                |        with:
                |          distribution: "temurin"
                |          java-version: "17"
                |      - uses: subosito/flutter-action@v2
                |        with:
                |          channel: "stable"
                |      - name: Generate Android platform files & clean tests
                |        run: |
                |          if [ ! -f "pubspec.yaml" ]; then
                |            PUB_DIR=$(dirname $(find . -maxdepth 3 -name "pubspec.yaml" | head -n 1))
                |            if [ -n "${'$'}PUB_DIR" ] && [ "${'$'}PUB_DIR" != "." ]; then
                |              cp -r "${'$'}PUB_DIR"/* .
                |            fi
                |          fi
                |          flutter create --platforms=android .
                |          rm -rf test
                |          MANIFEST="android/app/src/main/AndroidManifest.xml"
                |          if [ -f "${'$'}MANIFEST" ] && ! grep -q "android.permission.INTERNET" "${'$'}MANIFEST"; then
                |            sed -i 's|<application|<uses-permission android:name="android.permission.INTERNET"/>\n    <application|' "${'$'}MANIFEST"
                |          fi
                |      - run: flutter pub get
                |      - run: $buildCmd$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: $outputPath
                |          if-no-files-found: error
                """.trimMargin()
            }

            ProjectFramework.REACT_NATIVE -> {
                if (project.buildType == BuildOutputType.WINDOWS_APP) {
                    return """
                    |name: Build Windows App
                    |
                    |$triggerBlock
                    |
                    |jobs:
                    |  build-windows:
                    |    runs-on: windows-latest
                    |    timeout-minutes: 45
                    |    steps:
                    |      - uses: actions/checkout@v4
                    |      - uses: actions/setup-node@v4
                    |        with:
                    |          node-version: "20"
                    |      - run: npm install
                    |      - run: npm run build$envBlock
                    |      - uses: actions/upload-artifact@v4
                    |        with:
                    |          name: $slug-windows-x64
                    |          path: dist/**
                    |          if-no-files-found: error
                    """.trimMargin()
                }
                val gradleTask = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> "assembleDebug"
                    BuildOutputType.RELEASE_APK -> "assembleRelease"
                    BuildOutputType.RELEASE_AAB -> "bundleRelease"
                    BuildOutputType.WINDOWS_APP -> "assembleRelease"
                }
                val outputPath = when (project.buildType) {
                    BuildOutputType.RELEASE_AAB -> "android/app/build/outputs/bundle/release/*.aab"
                    else -> "android/app/build/outputs/apk/**/*.apk"
                }
                """
                |name: Build APK
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    timeout-minutes: 40
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: actions/setup-node@v4
                |        with:
                |          node-version: "20"
                |      - uses: actions/setup-java@v4
                |        with:
                |          distribution: "temurin"
                |          java-version: "17"
                |      - run: npm install
                |      - run: cd android && chmod +x gradlew && ./gradlew $gradleTask --no-daemon$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: $outputPath
                |          if-no-files-found: error
                """.trimMargin()
            }

            ProjectFramework.KOTLIN_NATIVE, ProjectFramework.CUSTOM_REPO -> {
                if (project.buildType == BuildOutputType.WINDOWS_APP) {
                    return """
                    |name: Build Windows App
                    |
                    |$triggerBlock
                    |
                    |jobs:
                    |  build-windows:
                    |    runs-on: windows-latest
                    |    timeout-minutes: 45
                    |    steps:
                    |      - uses: actions/checkout@v4
                    |      - uses: actions/setup-java@v4
                    |        with:
                    |          distribution: "temurin"
                    |          java-version: "21"
                    |      - uses: gradle/actions/setup-gradle@v4
                    |        with:
                    |          gradle-version: "8.10.2"
                    |      - name: Build Windows Desktop Distribution
                    |        run: gradle packageMsi packageExe --no-daemon --stacktrace$envBlock
                    |      - uses: actions/upload-artifact@v4
                    |        with:
                    |          name: $slug-windows-x64
                    |          path: "**/build/compose/binaries/main/**"
                    |          if-no-files-found: error
                    """.trimMargin()
                }
                val gradleTask = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> ":app:assembleDebug"
                    BuildOutputType.RELEASE_APK -> ":app:assembleRelease"
                    BuildOutputType.RELEASE_AAB -> ":app:bundleRelease"
                    BuildOutputType.WINDOWS_APP -> ":app:assembleRelease"
                }
                val outputPath = when (project.buildType) {
                    BuildOutputType.RELEASE_AAB -> "app/build/outputs/bundle/release/*.aab"
                    else -> "app/build/outputs/apk/**/*.apk"
                }
                """
                |name: Build APK
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    timeout-minutes: 40
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: actions/setup-java@v4
                |        with:
                |          distribution: "temurin"
                |          java-version: "21"
                |      - uses: android-actions/setup-android@v3
                |        with:
                |          packages: platform-tools
                |      - uses: gradle/actions/setup-gradle@v4
                |        with:
                |          gradle-version: "9.3.1"
                |      - name: Build Android output
                |        run: gradle $gradleTask --no-daemon --stacktrace$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: $outputPath
                |          if-no-files-found: error
                """.trimMargin()
            }

            ProjectFramework.CAPACITOR -> {
                if (project.buildType == BuildOutputType.WINDOWS_APP) {
                    return """
                    |name: Build Windows Web Bundle
                    |
                    |$triggerBlock
                    |
                    |jobs:
                    |  build-windows:
                    |    runs-on: windows-latest
                    |    timeout-minutes: 30
                    |    steps:
                    |      - uses: actions/checkout@v4
                    |      - uses: actions/setup-node@v4
                    |        with:
                    |          node-version: "20"
                    |      - run: npm install
                    |      - run: npm run build$envBlock
                    |      - uses: actions/upload-artifact@v4
                    |        with:
                    |          name: $slug-windows-x64
                    |          path: dist/**
                    |          if-no-files-found: error
                    """.trimMargin()
                }
                val gradleTask = if (project.buildType == BuildOutputType.DEBUG_APK) "assembleDebug" else "assembleRelease"
                """
                |name: Build APK
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    timeout-minutes: 40
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: actions/setup-node@v4
                |        with:
                |          node-version: "20"
                |      - uses: actions/setup-java@v4
                |        with:
                |          distribution: "temurin"
                |          java-version: "17"
                |      - run: npm install
                |      - run: npx cap sync android
                |      - run: cd android && chmod +x gradlew && ./gradlew $gradleTask --no-daemon$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: android/app/build/outputs/apk/**/*.apk
                |          if-no-files-found: error
                """.trimMargin()
            }
        }
    }
}
