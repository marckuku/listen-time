import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

java {
    sourceCompatibility = JavaVersion.VERSION_22
    targetCompatibility = JavaVersion.VERSION_22
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_22)
    }
}

dependencies {
    implementation(project(":sharedUI"))
    implementation(compose.desktop.currentOs)
    implementation(libs.cmp.runtime)
    implementation(libs.cmp.foundation)
    implementation(libs.cmp.ui)
    implementation(libs.cmp.material3)
    implementation(libs.cmp.components.resources)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
}

compose.desktop {
    application {
        mainClass = "io.github.marckuku.listentime.desktop.DesktopMainKt"
        jvmArgs += listOf(
            "--enable-native-access=ALL-UNNAMED",
            "-Dapple.awt.application.appearance=system",
            "-Dapple.awt.application.name=Listen Time",
            "-Xms64m",
            "-Xmx384m",
            "-XX:+UseG1GC",
            "-XX:MinHeapFreeRatio=15",
            "-XX:MaxHeapFreeRatio=30",
            "-XX:G1PeriodicGCInterval=60000",
            "-XX:SoftRefLRUPolicyMSPerMB=50",
        )

        // JEP 493 (JDK 24/25) omits `jmods/`, and Legado Rhino JS sources reflectively call Jsoup/Hutool/JDK APIs;
        // rely on minimal jlink runtime subset + native installer compression for lean, crash-free packages.
        buildTypes.release.proguard {
            version.set("7.8.2")
            isEnabled.set(false)
            optimize.set(false)
            obfuscate.set(false)
            configurationFiles.from(project.file("proguard-rules.pro"))
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Listen Time"
            // macOS jpackage & Windows MSI require major >= 1; semantic display version remains 0.3.5.
            packageVersion = "1.0.0"
            description = "Listen Time — Audiobooks, Music & Books"
            vendor = "Listen Time"
            licenseFile.set(rootProject.file("LICENSE"))

            // Minimal jlink module subset to keep desktop installers within 35-50 MB (no full 200 MB JDK).
            modules(
                "java.base",
                "java.desktop",
                "java.logging",
                "java.naming",
                "java.sql",
                "jdk.crypto.ec",
                "jdk.unsupported",
            )

            macOS {
                bundleID = "io.github.marckuku.listentime"
                dockName = "Listen Time"
            }

            windows {
                menuGroup = "Listen Time"
                perUserInstall = true
                upgradeUuid = "9B7253B4-8242-4D9E-9A55-76C0E34E2E19"
            }

            linux {
                packageName = "listen-time"
                menuGroup = "AudioVideo;Audio;Player;"
            }
        }
    }
}
