package com.example.data.model

enum class BuildErrorCategory {
    COMPILE_OR_IMPORT,
    DEPENDENCY_RESOLUTION,
    JAVA_GRADLE_VERSION,
    KEYSTORE_SIGNING,
    ANDROID_SDK_NDK,
    MANIFEST_OR_RESOURCE,
    WORKFLOW_OR_PERMISSIONS,
    MEMORY_OOM,
    GENERAL
}

data class ExtractedErrorEntry(
    val filePath: String?,
    val lineNumber: Int?,
    val summary: String
)

data class ExtractedBuildError(
    val category: BuildErrorCategory,
    val categoryTitle: String,
    val arabicTip: String,
    val extractedSnippet: String,
    val errorEntries: List<ExtractedErrorEntry>,
    val failedTaskName: String?,
    val hasFullRemoteLogs: Boolean,
    val aiPromptPayload: String
)

object BuildLogAnalyzer {
    private val timestampRegex = Regex("^\\d{4}-\\d{2}-\\d{2}T[0-9:.]+Z\\s*")
    private val kotlinCompilerErrorRegex = Regex(
        """^(?:e:\s*)?(?:file://)?(?:/home/runner/work/[^/]+/[^/]+/)?(.+?\.(?:kt|kts|java|xml|dart|gradle)):(\d+)(?::\d+)?\s*:?\s*(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val failedTaskRegex = Regex(
        """Execution failed for task\s+['"]([^'"]+)['"]""",
        RegexOption.IGNORE_CASE
    )
    private val errorKeywords = listOf(
        "##[error]",
        "FAILURE:",
        "* What went wrong:",
        "Execution failed for task",
        "Caused by:",
        "Unresolved reference",
        "Undefined name",
        "Could not resolve",
        "Could not find",
        "Exception:",
        "Error:",
        "ERROR:",
        "e: file://",
        "version solving failed",
        "AAPT:",
        "Resource not accessible by integration",
        "Process completed with exit code"
    )

    fun analyze(
        projectName: String,
        branch: String,
        headline: String,
        detail: String,
        rawLogs: String?
    ): ExtractedBuildError {
        val raw = rawLogs.orEmpty()
        val hasFullRemoteLogs = raw.contains("--- سجل البناء الكامل ---") ||
            raw.lines().count { it.isNotBlank() } > 25

        val cleanedLines = raw
            .lines()
            .map { it.replace(timestampRegex, "").trimEnd() }
            .filter { it.isNotBlank() }

        val failedTaskName = cleanedLines.firstNotNullOfOrNull { line ->
            failedTaskRegex.find(line)?.groupValues?.getOrNull(1)
        }

        val parsedEntries = mutableListOf<ExtractedErrorEntry>()
        val seenSummaries = mutableSetOf<String>()
        for (line in cleanedLines) {
            val match = kotlinCompilerErrorRegex.find(line.trim())
            if (match != null) {
                val rawPath = match.groupValues[1].trim()
                val shortPath = shortenRunnerPath(rawPath)
                val lineNum = match.groupValues[2].toIntOrNull()
                val msg = match.groupValues[3].trim()
                val key = "$shortPath:$lineNum:$msg"
                if (msg.isNotBlank() && seenSummaries.add(key)) {
                    parsedEntries += ExtractedErrorEntry(
                        filePath = shortPath,
                        lineNumber = lineNum,
                        summary = msg
                    )
                }
            } else if (
                line.contains("Could not resolve", ignoreCase = true) ||
                line.contains("Could not find", ignoreCase = true) ||
                line.contains("Execution failed for task", ignoreCase = true) ||
                line.contains("AAPT: error:", ignoreCase = true)
            ) {
                val trimmed = line.trim().removePrefix("##[error]").trim()
                if (trimmed.isNotBlank() && seenSummaries.add(trimmed)) {
                    parsedEntries += ExtractedErrorEntry(
                        filePath = null,
                        lineNumber = null,
                        summary = trimmed
                    )
                }
            }
            if (parsedEntries.size >= 8) break
        }

        val selectedIndices = linkedSetOf<Int>()
        cleanedLines.forEachIndexed { idx, line ->
            if (errorKeywords.any { kw -> line.contains(kw, ignoreCase = true) }) {
                val start = (idx - 1).coerceAtLeast(0)
                val end = (idx + 3).coerceAtMost(cleanedLines.lastIndex)
                for (i in start..end) {
                    selectedIndices.add(i)
                }
            }
        }

        val extractedLines = if (selectedIndices.isNotEmpty()) {
            selectedIndices.sorted().take(40).map { cleanedLines[it] }
        } else if (cleanedLines.isNotEmpty()) {
            cleanedLines.takeLast(24)
        } else {
            listOf(headline, detail).filter { it.isNotBlank() }
        }

        val snippet = extractedLines.joinToString("\n")
        val combinedLower = (snippet + "\n" + headline + "\n" + detail).lowercase()

        val (category, title, tip) = when {
            "unresolved reference" in combinedLower ||
                "undefined name" in combinedLower ||
                "e: file://" in combinedLower ||
                "cannot find symbol" in combinedLower ->
                Triple(
                    BuildErrorCategory.COMPILE_OR_IMPORT,
                    "خطأ برمجي في الكود أو الاستيراد (Import)",
                    "يوجد اسم دالة أو متغير أو استيراد مفقود في أحد ملفات الكود. انسخ الملخص أو راجع الملفات المحددة أدناه."
                )

            "could not resolve" in combinedLower ||
                "could not find" in combinedLower ||
                "version solving failed" in combinedLower ->
                Triple(
                    BuildErrorCategory.DEPENDENCY_RESOLUTION,
                    "نقص مكتبة أو تعارض إصدارات",
                    "تعذّر تنزيل إحدى المكتبات أو يوجد تعارض في الإصدارات داخل build.gradle أو pubspec.yaml."
                )

            "unsupported class file major version" in combinedLower ||
                "java_home" in combinedLower ||
                "sourceCompatibility" in combinedLower ->
                Triple(
                    BuildErrorCategory.JAVA_GRADLE_VERSION,
                    "تعارض إصدار Java مع Gradle",
                    "إصدار Java في ملف الـ workflow لا يتوافق مع إصدار Gradle أو Android Gradle Plugin."
                )

            "signing" in combinedLower || "keystore" in combinedLower ->
                Triple(
                    BuildErrorCategory.KEYSTORE_SIGNING,
                    "خطأ في مفتاح التوقيع (Keystore)",
                    "تأكد من إعداد مفتاح التوقيع الموحّد في الإعدادات ومن صلاحية سر SIGNING_KEY_BASE64 للمشروع."
                )

            "compilesdk" in combinedLower || "minsdk" in combinedLower || "ndk" in combinedLower ->
                Triple(
                    BuildErrorCategory.ANDROID_SDK_NDK,
                    "تعارض إصدار Android SDK",
                    "إحدى المكتبات تتطلب رفع compileSdk أو minSdk أو تحديد إصدار NDK متوافق."
                )

            "aapt:" in combinedLower ||
                "manifest merger failed" in combinedLower ||
                "resource linking failed" in combinedLower ->
                Triple(
                    BuildErrorCategory.MANIFEST_OR_RESOURCE,
                    "خطأ في الموارد أو ملف AndroidManifest",
                    "يوجد تعارض في موارد XML أو ملف AndroidManifest.xml. راجع اسم الملف والسطر الموضحين."
                )

            "resource not accessible by integration" in combinedLower ||
                "permission denied" in combinedLower ||
                "403" in combinedLower ->
                Triple(
                    BuildErrorCategory.WORKFLOW_OR_PERMISSIONS,
                    "نقص صلاحيات الـ Workflow أو GitHub",
                    "تأكد من تفعيل صلاحيات GITHUB_TOKEN المطلوبة في ملف .github/workflows ومن صلاحية التوكن."
                )

            "outofmemoryerror" in combinedLower || "metaspace" in combinedLower ->
                Triple(
                    BuildErrorCategory.MEMORY_OOM,
                    "نفاد ذاكرة البناء (Gradle Memory)",
                    "زِد ذاكرة Gradle في gradle.properties باستخدام org.gradle.jvmargs=-Xmx2048m."
                )

            else ->
                Triple(
                    BuildErrorCategory.GENERAL,
                    "ملخص سبب الفشل المستخرج من السجل",
                    "تم استخلاص أهم سطور الخطأ لتوفير الوقت. يمكنك نسخها أو تصفية السجل الكامل أدناه."
                )
        }

        val aiPayload = buildString {
            appendLine("أصلح خطأ البناء التالي في مشروع \"$projectName\" (الفرع: $branch)، وأرسل لي الملفات المعدّلة كاملة بدون اختصارات:")
            appendLine()
            appendLine("سبب الفشل الرئيسي: $headline")
            if (!failedTaskName.isNullOrBlank()) {
                appendLine("المهمة الفاشلة: $failedTaskName")
            }
            if (detail.isNotBlank()) {
                appendLine("التفاصيل: $detail")
            }
            if (parsedEntries.isNotEmpty()) {
                appendLine()
                appendLine("الأخطاء المحددة:")
                parsedEntries.forEach { entry ->
                    val loc = when {
                        entry.filePath != null && entry.lineNumber != null -> "${entry.filePath}:${entry.lineNumber}"
                        entry.filePath != null -> entry.filePath
                        else -> null
                    }
                    if (loc != null) {
                        appendLine("- $loc -> ${entry.summary}")
                    } else {
                        appendLine("- ${entry.summary}")
                    }
                }
            }
            appendLine()
            appendLine("سطور الخطأ المستخرجة من GitHub Actions:")
            appendLine("```")
            appendLine(snippet)
            appendLine("```")
        }.trim()

        return ExtractedBuildError(
            category = category,
            categoryTitle = title,
            arabicTip = tip,
            extractedSnippet = snippet,
            errorEntries = parsedEntries,
            failedTaskName = failedTaskName,
            hasFullRemoteLogs = hasFullRemoteLogs,
            aiPromptPayload = aiPayload
        )
    }

    fun filterLogLines(rawLogs: String?, errorsOnly: Boolean, query: String): String {
        val cleaned = rawLogs
            .orEmpty()
            .lines()
            .map { it.replace(timestampRegex, "").trimEnd() }
            .filter { it.isNotBlank() }

        val byType = if (errorsOnly) {
            cleaned.filter { line ->
                errorKeywords.any { kw -> line.contains(kw, ignoreCase = true) } ||
                    line.contains("[خطأ]") ||
                    kotlinCompilerErrorRegex.containsMatchIn(line.trim())
            }
        } else {
            cleaned
        }

        val q = query.trim()
        val byQuery = if (q.isNotBlank()) {
            byType.filter { it.contains(q, ignoreCase = true) }
        } else {
            byType
        }

        return byQuery.joinToString("\n")
    }

    private fun shortenRunnerPath(path: String): String {
        val marker = "/app/src/"
        val idx = path.indexOf(marker)
        if (idx >= 0) return path.substring(idx + 1)
        val parts = path.split("/")
        return if (parts.size > 4) parts.takeLast(4).joinToString("/") else path
    }
}
