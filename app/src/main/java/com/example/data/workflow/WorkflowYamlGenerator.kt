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
            |  workflow_dispatch:
            |  push:
            |    branches: [ "${project.branch}" ]
            """.trimMargin()
        } else {
            """
            |on:
            |  workflow_dispatch:
            """.trimMargin()
        }

        val signingStep = if (project.signApp && project.buildType != BuildOutputType.DEBUG_APK) {
            """
            |      - name: Configure Signing (${project.keystoreName})
            |        run: echo "Using keystore ${project.keystoreName} for ${project.packageName}"
            """.trimMargin() + "\n"
        } else {
            ""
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
                |name: BuildBox Android Release
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: subosito/flutter-action@v2
                |        with:
                |          flutter-version: "$cleanSdk"
                |      - run: flutter pub get
                |$signingStep      - run: $buildCmd$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: $outputPath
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
                |name: BuildBox React Native Build
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: actions/setup-node@v4
                |        with:
                |          node-version: "20"
                |      - uses: actions/setup-java@v4
                |        with:
                |          distribution: "temurin"
                |          java-version: "17"
                |      - run: npm ci
                |$signingStep      - run: cd android && ./gradlew $gradleTask$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: $outputPath
                """.trimMargin()
            }

            ProjectFramework.KOTLIN_NATIVE, ProjectFramework.CUSTOM_REPO -> {
                val gradleTask = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> "assembleDebug"
                    BuildOutputType.RELEASE_APK -> "assembleRelease"
                    BuildOutputType.RELEASE_AAB -> "bundleRelease"
                }
                val outputPath = when (project.buildType) {
                    BuildOutputType.RELEASE_AAB -> "app/build/outputs/bundle/release/*.aab"
                    else -> "app/build/outputs/apk/**/*.apk"
                }
                """
                |name: BuildBox Native Android Build
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: actions/setup-java@v4
                |        with:
                |          distribution: "temurin"
                |          java-version: "17"
                |      - uses: gradle/actions/setup-gradle@v4
                |$signingStep      - run: ./gradlew $gradleTask$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: $outputPath
                """.trimMargin()
            }

            ProjectFramework.CAPACITOR -> {
                val gradleTask = when (project.buildType) {
                    BuildOutputType.DEBUG_APK -> "assembleDebug"
                    BuildOutputType.RELEASE_APK -> "assembleRelease"
                    BuildOutputType.RELEASE_AAB -> "bundleRelease"
                }
                """
                |name: BuildBox Capacitor Android Build
                |
                |$triggerBlock
                |
                |jobs:
                |  build-apk:
                |    runs-on: ubuntu-latest
                |    steps:
                |      - uses: actions/checkout@v4
                |      - uses: actions/setup-node@v4
                |        with:
                |          node-version: "20"
                |      - run: npm ci && npx cap sync android
                |$signingStep      - run: cd android && ./gradlew $gradleTask$envBlock
                |      - uses: actions/upload-artifact@v4
                |        with:
                |          name: $slug-$artifactSuffix
                |          path: android/app/build/outputs/**/*.apk
                """.trimMargin()
            }
        }
    }
}
