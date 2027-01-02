import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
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
    implementation(compose.desktop.currentOs) {
        // Project uses Material 3 exclusively; exclude Material 2 (~1.4 MB).
        exclude(group = "org.jetbrains.compose.material", module = "material")
        exclude(group = "org.jetbrains.compose.material", module = "material-desktop")
    }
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

            // Minimal jlink module subset (SQLite uses JNI sqlite-bundled, not JDBC java.sql).
            modules(
                "java.base",
                "java.desktop",
                "java.logging",
                "jdk.crypto.ec",
                "jdk.unsupported",
            )

            macOS {
                bundleID = "io.github.marckuku.listentime"
                dockName = "Listen Time"
                infoPlist {
                    extraKeysRawXml = """
                        <key>CFBundleURLTypes</key>
                        <array>
                            <dict>
                                <key>CFBundleURLName</key>
                                <string>io.github.marckuku.listentime.source-import</string>
                                <key>CFBundleURLSchemes</key>
                                <array>
                                    <string>legado</string>
                                    <string>yuedu</string>
                                </array>
                            </dict>
                        </array>
                    """.trimIndent()
                }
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

private fun stripForeignNativeLibsFromJar(jarFile: File, nativeRootPrefix: String, keepPrefix: String): Boolean {
    val tmpJar = File(jarFile.parentFile, "${jarFile.name}.slim.tmp")
    var removedAny = false
    try {
        ZipFile(jarFile).use { zip ->
            ZipOutputStream(tmpJar.outputStream().buffered()).use { out ->
                out.setLevel(Deflater.BEST_COMPRESSION)
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    val isForeignNative = name.startsWith(nativeRootPrefix) &&
                        name != nativeRootPrefix &&
                        !name.startsWith(keepPrefix)
                    if (isForeignNative) {
                        removedAny = true
                        continue
                    }
                    val copy = ZipEntry(name).apply {
                        time = entry.time
                    }
                    out.putNextEntry(copy)
                    if (!entry.isDirectory) {
                        zip.getInputStream(entry).use { input -> input.copyTo(out) }
                    }
                    out.closeEntry()
                }
            }
        }
        if (removedAny) {
            Files.move(tmpJar.toPath(), jarFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } else {
            tmpJar.delete()
        }
    } catch (t: Throwable) {
        tmpJar.delete()
        throw t
    }
    return removedAny
}

private fun hostNativePrefixes(): Pair<String, String>? {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val arch = System.getProperty("os.arch").orEmpty().lowercase()
    val isArm64 = arch.contains("aarch64") || arch.contains("arm64")
    val isX64 = arch.contains("amd64") || arch.contains("x86_64")
    return when {
        os.contains("mac") && isArm64 -> "natives/osx_arm64/" to "jni/macos_aarch64/"
        os.contains("mac") && isX64 -> "natives/osx_x64/" to "jni/macos_x64/"
        os.contains("win") && isX64 -> "natives/windows_x64/" to "jni/windows_x64/"
        os.contains("linux") && isArm64 -> "natives/linux_arm64/" to "jni/linux_aarch64/"
        os.contains("linux") && isX64 -> "natives/linux_x64/" to "jni/linux_x64/"
        else -> null
    }
}

private val macosHelperSource = layout.projectDirectory.file("native/macos/RssWebViewHelper.m")
private val macosHelperArch: String
    get() {
        val arch = System.getProperty("os.arch").orEmpty().lowercase()
        return if (arch.contains("aarch64") || arch.contains("arm64")) "arm64" else "x64"
    }
private val macosHelperGenRoot = layout.buildDirectory.dir("generated/macos-webview-helper")
private val macosHelperOutput = macosHelperGenRoot.map {
    it.file("native/macos/$macosHelperArch/listentime-rss-webview")
}

val compileMacosRssWebViewHelper = tasks.register<Exec>("compileMacosRssWebViewHelper") {
    val isMacHost = System.getProperty("os.name").orEmpty().lowercase().contains("mac")
    onlyIf { isMacHost && macosHelperSource.asFile.isFile }
    inputs.file(macosHelperSource)
    outputs.file(macosHelperOutput)
    doFirst {
        macosHelperOutput.get().asFile.parentFile.mkdirs()
    }
    commandLine(
        "clang",
        "-O2",
        "-fobjc-arc",
        "-framework", "Cocoa",
        "-framework", "WebKit",
        macosHelperSource.asFile.absolutePath,
        "-o", macosHelperOutput.get().asFile.absolutePath,
    )
    doLast {
        val outFile = macosHelperOutput.get().asFile
        if (outFile.isFile) {
            outFile.setExecutable(true, false)
        }
    }
}

sourceSets.named("main") {
    resources.srcDir(macosHelperGenRoot)
}

tasks.named("processResources") {
    dependsOn(compileMacosRssWebViewHelper)
}

private fun installMacosWebViewHelper(distDir: File, helperBinary: File): File? {
    if (!System.getProperty("os.name").orEmpty().lowercase().contains("mac")) return null
    if (!helperBinary.isFile) return null
    var macApp: File? = null
    distDir.walkTopDown()
        .filter { it.isDirectory && it.extension == "app" }
        .forEach { appBundle ->
            val macOsDir = File(appBundle, "Contents/MacOS")
            if (macOsDir.isDirectory) {
                val target = File(macOsDir, "listentime-rss-webview")
                Files.copy(helperBinary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                target.setExecutable(true, false)
                macApp = appBundle
            }
        }
    return macApp
}

private fun slimDistributableNativeJars(distDir: File, macosHelperBinary: File) {
    val (sqliteKeep, quickjsKeep) = hostNativePrefixes() ?: return
    val appDirs = distDir.walkTopDown()
        .filter { it.isDirectory && it.name == "app" }
        .toList()
    var modifiedMacApp: File? = null
    for (appDir in appDirs) {
        val jars = appDir.listFiles { f -> f.isFile && f.extension == "jar" }.orEmpty()
        var modified = false
        for (jar in jars) {
            when {
                jar.name.contains("sqlite-bundled") -> {
                    if (stripForeignNativeLibsFromJar(jar, "natives/", sqliteKeep)) modified = true
                }
                jar.name.contains("quickjs-jvm") -> {
                    if (stripForeignNativeLibsFromJar(jar, "jni/", quickjsKeep)) modified = true
                }
            }
        }
        if (modified && appDir.parentFile?.name == "Contents" && appDir.parentFile?.parentFile?.extension == "app") {
            modifiedMacApp = appDir.parentFile.parentFile
        }
    }
    val helperApp = installMacosWebViewHelper(distDir, macosHelperBinary)
    val macApp = modifiedMacApp ?: helperApp
    if (macApp != null && System.getProperty("os.name").orEmpty().lowercase().contains("mac")) {
        val exitCode = ProcessBuilder("codesign", "--force", "--deep", "--sign", "-", macApp.absolutePath)
            .inheritIO()
            .start()
            .waitFor()
        check(exitCode == 0) { "codesign refresh failed for ${macApp.absolutePath} (exit $exitCode)" }
    }
}

private fun recompressDmgWithUlmo(dmgDir: File) {
    if (!System.getProperty("os.name").orEmpty().lowercase().contains("mac")) return
    val dmgs = dmgDir.listFiles { f -> f.isFile && f.extension.equals("dmg", ignoreCase = true) }.orEmpty()
    for (dmg in dmgs) {
        val tmpDmg = File(dmg.parentFile, "${dmg.nameWithoutExtension}.ulmo.tmp.dmg")
        try {
            tmpDmg.delete()
            val exitCode = ProcessBuilder(
                "hdiutil", "convert", dmg.absolutePath,
                "-format", "ULMO",
                "-o", tmpDmg.absolutePath,
                "-ov",
            ).inheritIO().start().waitFor()
            check(exitCode == 0 && tmpDmg.isFile) { "hdiutil ULMO recompression failed for ${dmg.name} (exit $exitCode)" }
            Files.move(tmpDmg.toPath(), dmg.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            if (tmpDmg.exists()) tmpDmg.delete()
        }
    }
}

afterEvaluate {
    listOf("createReleaseDistributableImpl", "createDistributableImpl").forEach { taskName ->
        tasks.findByName(taskName)?.apply {
            dependsOn(compileMacosRssWebViewHelper)
            doLast {
                val variant = if (taskName.contains("Release")) "main-release" else "main"
                val distDir = layout.buildDirectory.dir("compose/binaries/$variant/app").get().asFile
                if (distDir.isDirectory) {
                    slimDistributableNativeJars(distDir, macosHelperOutput.get().asFile)
                }
            }
        }
    }
    listOf("packageReleaseDmg", "packageDmg").forEach { taskName ->
        tasks.findByName(taskName)?.doLast {
            val variant = if (taskName.contains("Release")) "main-release" else "main"
            val dmgDir = layout.buildDirectory.dir("compose/binaries/$variant/dmg").get().asFile
            if (dmgDir.isDirectory) {
                recompressDmgWithUlmo(dmgDir)
            }
        }
    }
}
