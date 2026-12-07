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
                val buildCmd = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> "flutter build apk --debug"
                    BuildOutputType.RELEASE_APK -> "flutter build apk --release"
                    BuildOutputType.RELEASE_AAB -> "flutter build appbundle --release"
                }
                val outputPath = when (project.buildType) {
                    BuildOutputType.RELEASE_AAB -> "build/app/outputs/bundle/release/*.aab"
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
                val gradleTask = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> "assembleDebug"
                    BuildOutputType.RELEASE_APK -> "assembleRelease"
                    BuildOutputType.RELEASE_AAB -> "bundleRelease"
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
                val gradleTask = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> ":app:assembleDebug"
                    BuildOutputType.RELEASE_APK -> ":app:assembleRelease"
                    BuildOutputType.RELEASE_AAB -> ":app:bundleRelease"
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
