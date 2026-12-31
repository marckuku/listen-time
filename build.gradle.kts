plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// UI text belongs in string resources (values/ and values-zh/). Fail on string literals
// that look like user-facing text in Kotlin sources.
tasks.register("checkUiText") {
    group = "verification"
    description = "Fails when Kotlin sources contain hard-coded UI text."
    val sources = fileTree(rootDir) {
        include("**/src/**/*.kt")
        exclude("**/build/**")
        // Upstream sources read for reference; never part of this app.
        exclude("reference/**")
        exclude("Temp/**", "temp/**")
        exclude("**/Temp/**")
    }
    inputs.files(sources)
    doLast {
        val han = Regex("\"[^\"\\n]*\\p{IsHan}[^\"\\n]*\"")
        val uiLiteral = Regex("""(\bText\(\s*|\btext\s*=\s*|\bcontentDescription\s*=\s*)"[^"]""")
        // A literal that is data rather than a label — a folder name on disk, a value sent to a plugin — says so.
        val dataLiteral = Regex("""\bui-text:\s*data\b""")
        val problems = mutableListOf<String>()
        sources.forEach { file ->
            file.readLines().forEachIndexed { index, line ->
                if (line.trimStart().startsWith("//") || line.trimStart()
                        .startsWith("*")
                ) return@forEachIndexed
                if (dataLiteral.containsMatchIn(line)) return@forEachIndexed
                if (han.containsMatchIn(line) || uiLiteral.containsMatchIn(line)) {
                    problems += "${file.relativeTo(rootDir)}:${index + 1}: ${line.trim()}"
                }
            }
        }
        if (problems.isNotEmpty()) {
            throw GradleException(
                "Hard-coded UI text found, move it to string resources:\n" + problems.joinToString(
                    "\n"
                )
            )
        }

        // Cross-platform bilingual string resource symmetry gate (replaces Android-only Lint for CMP resources).
        val resourcePairs = listOf(
            file("app/src/main/res/values/strings.xml") to file("app/src/main/res/values-zh/strings.xml"),
            file("sharedUI/src/commonMain/composeResources/values/strings.xml") to file("sharedUI/src/commonMain/composeResources/values-zh/strings.xml"),
        )
        val xmlFactory = javax.xml.parsers.DocumentBuilderFactory.newInstance()
        val symmetryErrors = mutableListOf<String>()
        for ((enFile, zhFile) in resourcePairs) {
            if (!enFile.exists() && !zhFile.exists()) continue
            if (!enFile.exists() || !zhFile.exists()) {
                symmetryErrors += "Missing paired string resource file: ${enFile.relativeTo(rootDir)} <-> ${zhFile.relativeTo(rootDir)}"
                continue
            }
            fun parseKeys(xmlFile: File): Pair<Set<String>, Set<String>> {
                val doc = xmlFactory.newDocumentBuilder().parse(xmlFile)
                val translatable = LinkedHashSet<String>()
                val nonTranslatable = LinkedHashSet<String>()
                val children = doc.documentElement.childNodes
                for (i in 0 until children.length) {
                    val node = children.item(i)
                    if (node.nodeType != org.w3c.dom.Node.ELEMENT_NODE) continue
                    val el = node as org.w3c.dom.Element
                    val name = el.getAttribute("name")
                    if (name.isBlank()) continue
                    val key = "${el.tagName}:$name"
                    if (el.getAttribute("translatable") == "false") nonTranslatable += key else translatable += key
                }
                return translatable to nonTranslatable
            }
            val (enTranslatable, _) = parseKeys(enFile)
            val (zhTranslatable, zhNonTranslatable) = parseKeys(zhFile)
            val zhAll = zhTranslatable + zhNonTranslatable
            val missingInZh = (enTranslatable - zhAll).sorted()
            val extraInZh = (zhAll - enTranslatable).sorted()
            if (missingInZh.isNotEmpty()) {
                symmetryErrors += "${zhFile.relativeTo(rootDir)} missing keys: ${missingInZh.joinToString(", ")}"
            }
            if (extraInZh.isNotEmpty()) {
                symmetryErrors += "${zhFile.relativeTo(rootDir)} extra keys not in default locale: ${extraInZh.joinToString(", ")}"
            }
        }
        if (symmetryErrors.isNotEmpty()) {
            throw GradleException(
                "Bilingual string resource mismatch:\n" + symmetryErrors.joinToString("\n")
            )
        }
    }
}
