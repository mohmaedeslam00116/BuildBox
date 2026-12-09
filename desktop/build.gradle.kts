import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.jetbrains.compose)
}

group = "com.buildbox.desktop"
version = "2.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.okhttp)
    implementation(libs.org.json)
}

compose.desktop {
    application {
        mainClass = "com.buildbox.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "BuildBox"
            packageVersion = "2.0.0"
            description = "BuildBox Desktop - Build Android APKs, Windows Apps & GitHub Pages"
            vendor = "BuildBox"

            modules(
                "java.desktop",
                "java.logging",
                "java.naming",
                "java.net.http",
                "jdk.crypto.ec"
            )

            windows {
                menuGroup = "BuildBox"
                upgradeUuid = "8f4b7e3a-2d9c-4b5e-9a1f-6c3d8e7a9b01"
                perUserInstall = true
            }
        }
    }
}
