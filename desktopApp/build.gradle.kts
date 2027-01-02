import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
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
    implementation(libs.okhttp)
}

compose.desktop {
    application {
        mainClass = "io.github.marckuku.listentime.desktop.DesktopMainKt"
        jvmArgs += listOf(
            "--enable-native-access=ALL-UNNAMED",
            "-Dfile.encoding=UTF-8",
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
                iconFile.set(project.file("packaging/icons/app-icon.icns"))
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
                iconFile.set(project.file("packaging/icons/app-icon.ico"))
            }

            linux {
                packageName = "listen-time"
                menuGroup = "AudioVideo;Audio;Player;"
                iconFile.set(project.file("packaging/icons/app-icon.png"))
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

private val requireNativeHelpers =
    providers.gradleProperty("requireNativeHelpers").map { it.toBoolean() }.getOrElse(false)

private val hostOsName = System.getProperty("os.name").orEmpty().lowercase()
private val hostOsArch = System.getProperty("os.arch").orEmpty().lowercase()
private val isMacHost = hostOsName.contains("mac")
private val isWindowsHost = hostOsName.contains("win")
private val isLinuxHost = hostOsName.contains("linux")
private val hostArchTag = if (hostOsArch.contains("aarch64") || hostOsArch.contains("arm64")) "arm64" else "x64"

// --- macOS WKWebView helper ---
private val macosHelperSource = layout.projectDirectory.file("native/macos/RssWebViewHelper.m")
private val macosHelperGenRoot = layout.buildDirectory.dir("generated/macos-webview-helper")
private val macosHelperOutput = macosHelperGenRoot.map {
    it.file("native/macos/$hostArchTag/listentime-rss-webview")
}

val compileMacosRssWebViewHelper = tasks.register<Exec>("compileMacosRssWebViewHelper") {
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

// --- Windows WinRT Media DLL + Edge WebView2 helper ---
private val webView2NugetVersion = "1.0.2903.40"
private val webView2NugetUrl = "https://www.nuget.org/api/v2/package/Microsoft.Web.WebView2/$webView2NugetVersion"
private val webView2NugetSha256 = "ef128016dd1e51c59178c827ed5b8aa3322c57afa8675d930f8109505542ad74"
private val webView2SdkDir = layout.buildDirectory.dir("webview2-sdk")
private val winMediaSource = layout.projectDirectory.file("native/windows/WinMediaBridge.cpp")
private val winWebViewSource = layout.projectDirectory.file("native/windows/RssWebViewHelper.cpp")
private val windowsNativeGenRoot = layout.buildDirectory.dir("generated/windows-native")
private val winMediaOutput = windowsNativeGenRoot.map {
    it.file("native/windows/$hostArchTag/listentime-win-media.dll")
}
private val winWebViewOutput = windowsNativeGenRoot.map {
    it.file("native/windows/$hostArchTag/listentime-rss-webview.exe")
}

private fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            digest.update(buf, 0, n)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

val prepareWebView2Sdk = tasks.register("prepareWebView2Sdk") {
    onlyIf { isWindowsHost }
    val outDirProvider = webView2SdkDir
    outputs.dir(outDirProvider)
    doLast {
        val sdkDir = outDirProvider.get().asFile.apply { mkdirs() }
        val nupkg = File(sdkDir, "Microsoft.Web.WebView2.$webView2NugetVersion.nupkg")
        if (!nupkg.isFile || sha256Hex(nupkg) != webView2NugetSha256) {
            val tmp = File(sdkDir, "${nupkg.name}.tmp")
            URI(webView2NugetUrl).toURL().openStream().buffered().use { input ->
                tmp.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            val actualHash = sha256Hex(tmp)
            check(actualHash == webView2NugetSha256) {
                "WebView2 NuGet SHA-256 mismatch: expected $webView2NugetSha256, got $actualHash"
            }
            Files.move(tmp.toPath(), nupkg.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        val includeDir = File(sdkDir, "include").apply { mkdirs() }
        val libDir = File(sdkDir, "lib/$hostArchTag").apply { mkdirs() }
        val wanted = mapOf(
            "build/native/include/WebView2.h" to File(includeDir, "WebView2.h"),
            "build/native/include/WebView2EnvironmentOptions.h" to File(includeDir, "WebView2EnvironmentOptions.h"),
            "build/native/$hostArchTag/WebView2LoaderStatic.lib" to File(libDir, "WebView2LoaderStatic.lib"),
        )
        ZipFile(nupkg).use { zip ->
            for ((entryName, dest) in wanted) {
                val entry = zip.getEntry(entryName)
                    ?: error("Missing entry $entryName inside WebView2 NuGet package")
                zip.getInputStream(entry).use { input ->
                    dest.outputStream().buffered().use { output -> input.copyTo(output) }
                }
            }
        }
    }
}

private fun runLoggedProcess(command: List<String>, workingDir: File? = null): Int {
    val builder = ProcessBuilder(command).redirectErrorStream(true)
    if (workingDir != null) {
        builder.directory(workingDir)
    }
    val proc = builder.start()
    proc.inputStream.bufferedReader().useLines { lines ->
        lines.forEach { println(it) }
    }
    return proc.waitFor()
}

private fun findMsvcVcVarsBat(archTag: String): File? {
    val pf86 = System.getenv("ProgramFiles(x86)") ?: "C:\\Program Files (x86)"
    val vswhere = File(pf86, "Microsoft Visual Studio\\Installer\\vswhere.exe")
    if (!vswhere.isFile) return null
    val installPath = runCatching {
        val p = ProcessBuilder(
            vswhere.absolutePath,
            "-latest",
            "-products", "*",
            "-requires", "Microsoft.VisualStudio.Component.VC.Tools.x86.x64",
            "-property", "installationPath",
        ).redirectErrorStream(true).start()
        val text = p.inputStream.bufferedReader().readText().trim()
        if (p.waitFor() == 0) text.lineSequence().firstOrNull()?.trim() else null
    }.getOrNull() ?: return null
    val batName = if (archTag == "arm64") "vcvarsarm64.bat" else "vcvars64.bat"
    val candidate = File(installPath, "VC\\Auxiliary\\Build\\$batName")
    return candidate.takeIf { it.isFile }
}

val compileWindowsNativeHelpers = tasks.register("compileWindowsNativeHelpers") {
    onlyIf { isWindowsHost }
    dependsOn(prepareWebView2Sdk)
    inputs.files(winMediaSource, winWebViewSource)
    outputs.files(winMediaOutput, winWebViewOutput)
    doLast {
        val sdkDir = webView2SdkDir.get().asFile
        val includeDir = File(sdkDir, "include")
        val loaderLib = File(sdkDir, "lib/$hostArchTag/WebView2LoaderStatic.lib")
        val mediaOut = winMediaOutput.get().asFile.apply { parentFile.mkdirs() }
        val webOut = winWebViewOutput.get().asFile.apply { parentFile.mkdirs() }
        val objDir = layout.buildDirectory.dir("tmp/windows-native-obj").get().asFile.apply { mkdirs() }

        val clInPath = runCatching {
            ProcessBuilder("where", "cl.exe").redirectErrorStream(true).start().waitFor() == 0
        }.getOrDefault(false)
        val vcvars = if (clInPath) null else findMsvcVcVarsBat(hostArchTag)
        if (!clInPath && vcvars == null) {
            if (requireNativeHelpers) {
                error("MSVC cl.exe / vcvars64.bat not found for Windows native helpers compilation")
            }
            logger.warn("MSVC cl.exe not found; skipping Windows native helpers compilation.")
            return@doLast
        }

        val mediaCmd = "cl.exe /nologo /O2 /MT /std:c++20 /EHsc /utf-8 /LD " +
            "\"${winMediaSource.asFile.absolutePath}\" " +
            "/Fo\"${File(objDir, "WinMediaBridge.obj").absolutePath}\" " +
            "/Fe\"${mediaOut.absolutePath}\" " +
            "/link /DLL /IMPLIB:\"${File(objDir, "listentime-win-media.lib").absolutePath}\" " +
            "windowsapp.lib ole32.lib user32.lib dwmapi.lib comctl32.lib mfplat.lib mfreadwrite.lib mfuuid.lib"

        val webCmd = "cl.exe /nologo /O2 /MT /std:c++20 /EHsc /utf-8 " +
            "/I\"${includeDir.absolutePath}\" " +
            "\"${winWebViewSource.asFile.absolutePath}\" " +
            "\"${loaderLib.absolutePath}\" " +
            "/Fo\"${File(objDir, "RssWebViewHelper.obj").absolutePath}\" " +
            "/Fe\"${webOut.absolutePath}\" " +
            "/link /SUBSYSTEM:WINDOWS /ENTRY:mainCRTStartup " +
            "user32.lib gdi32.lib shell32.lib ole32.lib oleaut32.lib uuid.lib dwmapi.lib advapi32.lib version.lib shlwapi.lib"

        val scriptFile = File(objDir, "build-win-native.bat")
        val batBody = buildString {
            appendLine("@echo off")
            if (vcvars != null) {
                appendLine("call \"${vcvars.absolutePath}\" || exit /b 1")
            }
            appendLine("echo [WinNative] Compiling WinMediaBridge.cpp...")
            appendLine("$mediaCmd || exit /b 1")
            appendLine("echo [WinNative] Compiling RssWebViewHelper.cpp...")
            appendLine("$webCmd || exit /b 1")
        }
        scriptFile.writeText(batBody, Charsets.UTF_8)

        val exitCode = runLoggedProcess(listOf("cmd.exe", "/c", scriptFile.absolutePath), objDir)
        check(exitCode == 0 && mediaOut.isFile && webOut.isFile) {
            "Windows native helper compilation failed (exit $exitCode)"
        }
    }
}

// --- Linux WebKitGTK helper & MPRIS2/X11 native bridge ---
private val linuxHelperSource = layout.projectDirectory.file("native/linux/RssWebViewHelper.c")
private val linuxBridgeSource = layout.projectDirectory.file("native/linux/LinuxNativeBridge.c")
private val linuxHelperGenRoot = layout.buildDirectory.dir("generated/linux-native")
private val linuxHelperOutput = linuxHelperGenRoot.map {
    it.file("native/linux/$hostArchTag/listentime-rss-webview")
}
private val linuxBridgeOutput = linuxHelperGenRoot.map {
    it.file("native/linux/$hostArchTag/liblistentime-linux-bridge.so")
}

val compileLinuxNativeBridge = tasks.register("compileLinuxNativeBridge") {
    onlyIf { isLinuxHost && linuxBridgeSource.asFile.isFile }
    inputs.file(linuxBridgeSource)
    outputs.file(linuxBridgeOutput)
    doLast {
        val hasGio = runCatching {
            ProcessBuilder("pkg-config", "--exists", "gio-2.0").redirectErrorStream(true).start().waitFor() == 0
        }.getOrDefault(false)
        if (!hasGio) {
            if (requireNativeHelpers) {
                error("gio-2.0 dev package not found via pkg-config for Linux native bridge")
            }
            logger.warn("gio-2.0 dev package not found; skipping Linux native bridge compilation.")
            return@doLast
        }
        fun pkgConfig(flag: String): List<String> {
            val proc = ProcessBuilder("pkg-config", flag, "gio-2.0").redirectErrorStream(false).start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            check(proc.waitFor() == 0) { "pkg-config $flag gio-2.0 failed" }
            return out.split(Regex("\\s+")).filter { it.isNotBlank() }
        }
        val outFile = linuxBridgeOutput.get().asFile.apply { parentFile.mkdirs() }
        val cmd = buildList {
            add("gcc")
            add("-O2")
            add("-std=c11")
            add("-shared")
            add("-fPIC")
            add("-Wall")
            add("-Wno-deprecated-declarations")
            addAll(pkgConfig("--cflags"))
            add(linuxBridgeSource.asFile.absolutePath)
            add("-o")
            add(outFile.absolutePath)
            addAll(pkgConfig("--libs"))
            add("-ldl")
            add("-lpthread")
        }
        val exitCode = runLoggedProcess(cmd)
        check(exitCode == 0 && outFile.isFile) { "Linux native bridge compilation failed (exit $exitCode)" }
        outFile.setExecutable(true, false)
    }
}

val compileLinuxRssWebViewHelper = tasks.register("compileLinuxRssWebViewHelper") {
    onlyIf { isLinuxHost && linuxHelperSource.asFile.isFile }
    inputs.file(linuxHelperSource)
    outputs.file(linuxHelperOutput)
    doLast {
        val pkgName = listOf("webkit2gtk-4.1", "webkit2gtk-4.0").firstOrNull { pkg ->
            runCatching {
                ProcessBuilder("pkg-config", "--exists", pkg).redirectErrorStream(true).start().waitFor() == 0
            }.getOrDefault(false)
        }
        if (pkgName == null) {
            if (requireNativeHelpers) {
                error("Neither webkit2gtk-4.1 nor webkit2gtk-4.0 found via pkg-config")
            }
            logger.warn("webkit2gtk dev package not found; skipping Linux WebView helper compilation.")
            return@doLast
        }
        fun pkgConfig(flag: String): List<String> {
            val proc = ProcessBuilder("pkg-config", flag, pkgName).redirectErrorStream(false).start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            check(proc.waitFor() == 0) { "pkg-config $flag $pkgName failed" }
            return out.split(Regex("\\s+")).filter { it.isNotBlank() }
        }
        val outFile = linuxHelperOutput.get().asFile.apply { parentFile.mkdirs() }
        val cmd = buildList {
            add("gcc")
            add("-O2")
            add("-std=c11")
            add("-Wall")
            add("-Wno-deprecated-declarations")
            addAll(pkgConfig("--cflags"))
            add(linuxHelperSource.asFile.absolutePath)
            add("-o")
            add(outFile.absolutePath)
            addAll(pkgConfig("--libs"))
        }
        val exitCode = runLoggedProcess(cmd)
        check(exitCode == 0 && outFile.isFile) { "Linux WebView helper compilation failed (exit $exitCode)" }
        outFile.setExecutable(true, false)
    }
}

sourceSets.named("main") {
    resources.srcDir(macosHelperGenRoot)
    resources.srcDir(windowsNativeGenRoot)
    resources.srcDir(linuxHelperGenRoot)
}

tasks.named("processResources") {
    dependsOn(
        compileMacosRssWebViewHelper,
        compileWindowsNativeHelpers,
        compileLinuxRssWebViewHelper,
        compileLinuxNativeBridge,
    )
}

private fun installMacosWebViewHelper(distDir: File, helperBinary: File): File? {
    if (!isMacHost) return null
    if (!helperBinary.isFile) {
        if (requireNativeHelpers) error("Expected macOS WebView helper missing: ${helperBinary.absolutePath}")
        return null
    }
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

private fun installWindowsAndLinuxHelpers(
    distDir: File,
    winMediaDll: File,
    winWebViewExe: File,
    linuxWebViewBin: File,
    linuxBridgeSo: File,
) {
    val appDirs = distDir.walkTopDown().filter { it.isDirectory && it.name == "app" }.toList()
    if (isWindowsHost) {
        if (requireNativeHelpers && (!winMediaDll.isFile || !winWebViewExe.isFile)) {
            error("Expected Windows native helpers missing under ${winMediaDll.parentFile.absolutePath}")
        }
        for (appDir in appDirs) {
            if (winMediaDll.isFile) {
                Files.copy(winMediaDll.toPath(), File(appDir, "listentime-win-media.dll").toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            if (winWebViewExe.isFile) {
                Files.copy(winWebViewExe.toPath(), File(appDir, "listentime-rss-webview.exe").toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }
    if (isLinuxHost) {
        if (requireNativeHelpers && !linuxWebViewBin.isFile) {
            error("Expected Linux WebView helper missing: ${linuxWebViewBin.absolutePath}")
        }
        if (requireNativeHelpers && !linuxBridgeSo.isFile) {
            error("Expected Linux native bridge missing: ${linuxBridgeSo.absolutePath}")
        }
        if (linuxWebViewBin.isFile || linuxBridgeSo.isFile) {
            for (appDir in appDirs) {
                if (linuxWebViewBin.isFile) {
                    val target = File(appDir, "listentime-rss-webview")
                    Files.copy(linuxWebViewBin.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    target.setExecutable(true, false)
                    val siblingBin = appDir.parentFile?.parentFile?.let { File(it, "bin") }
                    if (siblingBin != null && siblingBin.isDirectory) {
                        val binTarget = File(siblingBin, "listentime-rss-webview")
                        Files.copy(linuxWebViewBin.toPath(), binTarget.toPath(), StandardCopyOption.REPLACE_EXISTING)
                        binTarget.setExecutable(true, false)
                    }
                }
                if (linuxBridgeSo.isFile) {
                    val soTarget = File(appDir, "liblistentime-linux-bridge.so")
                    Files.copy(linuxBridgeSo.toPath(), soTarget.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    soTarget.setExecutable(true, false)
                }
            }
        }
    }
}

private fun slimDistributableNativeJars(
    distDir: File,
    macosHelperBinary: File,
    winMediaDll: File,
    winWebViewExe: File,
    linuxWebViewBin: File,
    linuxBridgeSo: File,
) {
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
    installWindowsAndLinuxHelpers(distDir, winMediaDll, winWebViewExe, linuxWebViewBin, linuxBridgeSo)
    val helperApp = installMacosWebViewHelper(distDir, macosHelperBinary)
    val macApp = modifiedMacApp ?: helperApp
    if (macApp != null && isMacHost) {
        val exitCode = runLoggedProcess(listOf("codesign", "--force", "--deep", "--sign", "-", macApp.absolutePath))
        check(exitCode == 0) { "codesign refresh failed for ${macApp.absolutePath} (exit $exitCode)" }
    }
}

private fun appendDebField(controlText: String, field: String, additions: List<String>): String {
    val lines = controlText.lines().toMutableList()
    val idx = lines.indexOfFirst { it.startsWith("$field:") }
    if (idx >= 0) {
        val existing = lines[idx].substringAfter("$field:").trim()
        val items = existing.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        for (add in additions) {
            if (items.none { it == add || it.startsWith("${add.substringBefore(' ')} ") }) {
                items += add
            }
        }
        lines[idx] = "$field: ${items.joinToString(", ")}"
    } else {
        val insertAt = lines.indexOfFirst { it.isBlank() }.let { if (it >= 0) it else lines.size }
        lines.add(insertAt, "$field: ${additions.joinToString(", ")}")
    }
    return lines.joinToString("\n")
}

private fun patchLinuxDeb(debDir: File) {
    if (!isLinuxHost) return
    val debs = debDir.listFiles { f -> f.isFile && f.extension.equals("deb", ignoreCase = true) }.orEmpty()
    for (deb in debs) {
        val workDir = Files.createTempDirectory("lt-deb-patch-").toFile()
        val unpackDir = File(workDir, "pkg")
        val tmpDeb = File(deb.parentFile, "${deb.nameWithoutExtension}.patched.tmp.deb")
        try {
            val extractRc = runLoggedProcess(listOf("dpkg-deb", "-R", deb.absolutePath, unpackDir.absolutePath))
            check(extractRc == 0) { "dpkg-deb -R failed for ${deb.name} (exit $extractRc)" }

            val controlFile = File(unpackDir, "DEBIAN/control")
            check(controlFile.isFile) { "Missing DEBIAN/control in ${deb.name}" }
            var control = controlFile.readText(Charsets.UTF_8)
            control = appendDebField(control, "Depends", listOf("libmpv2 | libmpv1"))
            control = appendDebField(
                control,
                "Recommends",
                listOf("libwebkit2gtk-4.1-0 | libwebkit2gtk-4.0-37", "speech-dispatcher", "libsecret-1-0", "ffmpeg"),
            )
            if (!control.endsWith("\n")) control += "\n"
            controlFile.writeText(control, Charsets.UTF_8)

            // Patch .desktop entry for legado:// and yuedu:// URL schemes.
            unpackDir.walkTopDown()
                .filter { it.isFile && it.extension == "desktop" }
                .forEach { desktopFile ->
                    val lines = desktopFile.readLines(Charsets.UTF_8).toMutableList()
                    var hasMime = false
                    for (i in lines.indices) {
                        val line = lines[i]
                        if (line.startsWith("Exec=") && !line.contains("%u") && !line.contains("%U")) {
                            lines[i] = "$line %u"
                        } else if (line.startsWith("MimeType=")) {
                            hasMime = true
                            val existing = line.substringAfter("MimeType=").trim().trimEnd(';')
                            val parts = existing.split(';').filter { it.isNotBlank() }.toMutableSet()
                            parts += "x-scheme-handler/legado"
                            parts += "x-scheme-handler/yuedu"
                            lines[i] = "MimeType=${parts.joinToString(";")};"
                        }
                    }
                    if (!hasMime) {
                        lines += "MimeType=x-scheme-handler/legado;x-scheme-handler/yuedu;"
                    }
                    desktopFile.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8)
                }

            // Refresh desktop database on install best-effort.
            val postInst = File(unpackDir, "DEBIAN/postinst")
            val hookLine = "command -v update-desktop-database >/dev/null 2>&1 && update-desktop-database -q /usr/share/applications || true"
            if (postInst.isFile) {
                val existing = postInst.readText(Charsets.UTF_8)
                if (!existing.contains("update-desktop-database")) {
                    postInst.writeText(existing.trimEnd() + "\n$hookLine\n", Charsets.UTF_8)
                }
            } else {
                postInst.writeText("#!/bin/sh\nset -e\n$hookLine\n", Charsets.UTF_8)
            }
            postInst.setExecutable(true, false)

            // Ensure bundled WebView helper stays executable inside the deb payload.
            unpackDir.walkTopDown()
                .filter { it.isFile && it.name == "listentime-rss-webview" }
                .forEach { it.setExecutable(true, false) }

            val repackRc = runLoggedProcess(
                listOf("dpkg-deb", "--root-owner-group", "-Zxz", "-b", unpackDir.absolutePath, tmpDeb.absolutePath),
            )
            check(repackRc == 0 && tmpDeb.isFile) { "dpkg-deb -b failed for ${deb.name} (exit $repackRc)" }
            Files.move(tmpDeb.toPath(), deb.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            if (tmpDeb.exists()) tmpDeb.delete()
            workDir.deleteRecursively()
        }
    }
}

private fun recompressDmgWithUlmo(dmgDir: File) {
    if (!isMacHost) return
    val dmgs = dmgDir.listFiles { f -> f.isFile && f.extension.equals("dmg", ignoreCase = true) }.orEmpty()
    for (dmg in dmgs) {
        val tmpDmg = File(dmg.parentFile, "${dmg.nameWithoutExtension}.ulmo.tmp.dmg")
        try {
            tmpDmg.delete()
            val exitCode = runLoggedProcess(
                listOf(
                    "hdiutil", "convert", dmg.absolutePath,
                    "-format", "ULMO",
                    "-o", tmpDmg.absolutePath,
                    "-ov",
                ),
            )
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
            dependsOn(compileMacosRssWebViewHelper, compileWindowsNativeHelpers, compileLinuxRssWebViewHelper, compileLinuxNativeBridge)
            doLast {
                val variant = if (taskName.contains("Release")) "main-release" else "main"
                val distDir = layout.buildDirectory.dir("compose/binaries/$variant/app").get().asFile
                if (distDir.isDirectory) {
                    slimDistributableNativeJars(
                        distDir = distDir,
                        macosHelperBinary = macosHelperOutput.get().asFile,
                        winMediaDll = winMediaOutput.get().asFile,
                        winWebViewExe = winWebViewOutput.get().asFile,
                        linuxWebViewBin = linuxHelperOutput.get().asFile,
                        linuxBridgeSo = linuxBridgeOutput.get().asFile,
                    )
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
    listOf("packageReleaseDeb", "packageDeb").forEach { taskName ->
        tasks.findByName(taskName)?.doLast {
            val variant = if (taskName.contains("Release")) "main-release" else "main"
            val debDir = layout.buildDirectory.dir("compose/binaries/$variant/deb").get().asFile
            if (debDir.isDirectory) {
                patchLinuxDeb(debDir)
            }
        }
    }
}
