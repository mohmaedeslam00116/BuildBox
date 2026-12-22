package com.example.data.zip

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * Validates and reads project ZIP archives with strict bounds against path traversal,
 * zip bombs, duplicate normalized paths, and excessive memory allocation.
 */
object ZipSafetyValidator {
    const val DEFAULT_MAX_ENTRIES = 5000
    const val DEFAULT_MAX_ENTRY_BYTES = 50L * 1024L * 1024L // 50 MB per file (matches GitHub REST API practical limit)
    const val DEFAULT_MAX_TOTAL_BYTES = 250L * 1024L * 1024L // 250 MB total uncompressed
    const val DEFAULT_MAX_PATH_LENGTH = 512
    const val DEFAULT_MAX_PATH_DEPTH = 24
    const val DEFAULT_MAX_COMPRESSION_RATIO = 100L

    data class Limits(
        val maxEntries: Int = DEFAULT_MAX_ENTRIES,
        val maxEntryBytes: Long = DEFAULT_MAX_ENTRY_BYTES,
        val maxTotalBytes: Long = DEFAULT_MAX_TOTAL_BYTES,
        val maxPathLength: Int = DEFAULT_MAX_PATH_LENGTH,
        val maxPathDepth: Int = DEFAULT_MAX_PATH_DEPTH,
        val maxCompressionRatio: Long = DEFAULT_MAX_COMPRESSION_RATIO
    )

    data class InspectionSummary(
        val paths: List<String>,
        val totalUncompressedBytes: Long
    )

    sealed class ValidationResult<out T> {
        data class Success<T>(val value: T) : ValidationResult<T>()
        data class Failure(val message: String) : ValidationResult<Nothing>()
    }

    /**
     * Normalizes and validates a single ZIP entry path.
     * Rejects absolute paths, Windows drive letters, UNC paths, NUL bytes,
     * `.` and `..` traversal segments, and excessive depth/length.
     */
    fun validateAndNormalizePath(rawName: String, limits: Limits = Limits()): String? {
        if (rawName.isBlank() || rawName.indexOf('\u0000') >= 0) return null

        val slashNormalized = rawName.replace('\\', '/')
        // Reject absolute paths, UNC paths, or Windows drive prefixes (e.g., C:/foo)
        if (slashNormalized.startsWith("/") || slashNormalized.startsWith("//")) return null
        if (slashNormalized.length >= 2 && slashNormalized[1] == ':' && slashNormalized[0].isLetter()) return null

        val trimmed = slashNormalized.trimEnd('/')
        if (trimmed.isEmpty() || trimmed.length > limits.maxPathLength) return null

        val segments = trimmed.split('/')
        if (segments.size > limits.maxPathDepth) return null

        for (seg in segments) {
            if (seg.isEmpty() || seg == "." || seg == "..") return null
            if (seg.indexOf('\u0000') >= 0) return null
        }
        return segments.joinToString("/")
    }

    fun shouldIgnoreProjectEntry(normalizedPath: String): Boolean {
        return normalizedPath.isBlank() ||
            normalizedPath.startsWith(".git/") ||
            normalizedPath.contains("/.git/") ||
            normalizedPath.startsWith("__MACOSX/") ||
            normalizedPath.contains("/__MACOSX/") ||
            normalizedPath.startsWith("build/") ||
            normalizedPath.startsWith(".dart_tool/") ||
            normalizedPath.startsWith(".gradle/") ||
            normalizedPath.startsWith("node_modules/")
    }

    fun stripCommonRootPrefix(paths: List<String>): List<String> {
        if (paths.isEmpty()) return paths
        val firstSegments = paths.map { it.substringBefore("/", "") }
        val candidate = firstSegments.first()
        if (candidate.isNotBlank() && paths.all { it.startsWith("$candidate/") }) {
            return paths.map { it.removePrefix("$candidate/") }
        }
        return paths
    }

    /**
     * Inspects a ZIP stream without retaining file bytes in memory.
     */
    fun inspectZipStream(
        inputStream: InputStream,
        limits: Limits = Limits()
    ): ValidationResult<InspectionSummary> {
        val rawPaths = mutableListOf<String>()
        val seenPaths = HashSet<String>()
        var totalBytes = 0L

        return try {
            ZipInputStream(inputStream).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val normalized = validateAndNormalizePath(entry.name, limits)
                            ?: return ValidationResult.Failure("مسار غير آمن داخل الأرشيف: ${entry.name}")

                        if (!shouldIgnoreProjectEntry(normalized)) {
                            if (!seenPaths.add(normalized)) {
                                return ValidationResult.Failure("يحتوي الأرشيف على مسار مكرر: $normalized")
                            }
                            if (rawPaths.size >= limits.maxEntries) {
                                return ValidationResult.Failure("تجاوز الأرشيف الحد الأقصى للملفات (${limits.maxEntries} ملف).")
                            }

                            val declaredSize = entry.size
                            if (declaredSize > limits.maxEntryBytes) {
                                return ValidationResult.Failure("الملف '$normalized' يتجاوز الحد الأقصى المسموح (${limits.maxEntryBytes / (1024 * 1024)} MB).")
                            }

                            val actualBytes = countEntryBytesBounded(zis, entry, limits)
                                ?: return ValidationResult.Failure("الملف '$normalized' يتجاوز حد الأمان للحجم أو نسبة الضغط.")

                            totalBytes += actualBytes
                            if (totalBytes > limits.maxTotalBytes) {
                                return ValidationResult.Failure("الحجم الإجمالي للمشروع يتجاوز الحد المسموح (${limits.maxTotalBytes / (1024 * 1024)} MB).")
                            }
                            rawPaths.add(normalized)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (rawPaths.isEmpty()) {
                return ValidationResult.Failure("ملف الـ ZIP فارغ أو لا يحتوي على ملفات مشروع صالحة.")
            }

            val stripped = stripCommonRootPrefix(rawPaths)
            if (stripped.toSet().size != stripped.size) {
                return ValidationResult.Failure("تعارض في أسماء الملفات بعد إزالة المجلد الجذري للأرشيف.")
            }

            ValidationResult.Success(InspectionSummary(paths = stripped, totalUncompressedBytes = totalBytes))
        } catch (e: Exception) {
            ValidationResult.Failure("تعذّر قراءة ملف الـ ZIP: ${e.message ?: "ملف تالف"}")
        }
    }

    /**
     * Reads and validates all project entries into a map with strict memory/size bounds.
     */
    fun readValidatedEntries(
        inputStream: InputStream,
        limits: Limits = Limits()
    ): ValidationResult<Map<String, ByteArray>> {
        val rawMap = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L

        return try {
            ZipInputStream(inputStream).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val normalized = validateAndNormalizePath(entry.name, limits)
                            ?: return ValidationResult.Failure("مسار غير آمن داخل الأرشيف: ${entry.name}")

                        if (!shouldIgnoreProjectEntry(normalized)) {
                            if (rawMap.containsKey(normalized)) {
                                return ValidationResult.Failure("يحتوي الأرشيف على مسار مكرر: $normalized")
                            }
                            if (rawMap.size >= limits.maxEntries) {
                                return ValidationResult.Failure("تجاوز الأرشيف الحد الأقصى للملفات (${limits.maxEntries} ملف).")
                            }

                            val bytes = readEntryBytesBounded(zis, entry, totalBytes, limits)
                                ?: return ValidationResult.Failure("الملف '$normalized' أو الأرشيف يتجاوز حدود الأمان للحجم أو الضغط.")

                            totalBytes += bytes.size
                            rawMap[normalized] = bytes
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (rawMap.isEmpty()) {
                return ValidationResult.Failure("ملف الـ ZIP فارغ أو لا يحتوي على ملفات مشروع صالحة.")
            }

            val oldKeys = rawMap.keys.toList()
            val strippedKeys = stripCommonRootPrefix(oldKeys)
            if (strippedKeys.toSet().size != strippedKeys.size) {
                return ValidationResult.Failure("تعارض في أسماء الملفات بعد إزالة المجلد الجذري للأرشيف.")
            }

            val result = linkedMapOf<String, ByteArray>()
            for (i in oldKeys.indices) {
                result[strippedKeys[i]] = rawMap.getValue(oldKeys[i])
            }
            ValidationResult.Success(result)
        } catch (e: Exception) {
            ValidationResult.Failure("تعذّر فك ضغط الأرشيف: ${e.message ?: "ملف تالف"}")
        }
    }

    private fun countEntryBytesBounded(
        zis: ZipInputStream,
        entry: ZipEntry,
        limits: Limits
    ): Long? {
        val buffer = ByteArray(65536)
        var entryTotal = 0L
        while (true) {
            val read = zis.read(buffer)
            if (read == -1) break
            entryTotal += read
            if (entryTotal > limits.maxEntryBytes) return null
            val compressed = entry.compressedSize
            if (compressed > 0 && entryTotal > 1024L * 1024L && (entryTotal / compressed) > limits.maxCompressionRatio) {
                return null
            }
        }
        return entryTotal
    }

    private fun readEntryBytesBounded(
        zis: ZipInputStream,
        entry: ZipEntry,
        currentTotalBytes: Long,
        limits: Limits
    ): ByteArray? {
        val baos = ByteArrayOutputStream()
        val buffer = ByteArray(65536)
        var entryTotal = 0L
        while (true) {
            val read = zis.read(buffer)
            if (read == -1) break
            entryTotal += read
            if (entryTotal > limits.maxEntryBytes) return null
            if (currentTotalBytes + entryTotal > limits.maxTotalBytes) return null
            val compressed = entry.compressedSize
            if (compressed > 0 && entryTotal > 1024L * 1024L && (entryTotal / compressed) > limits.maxCompressionRatio) {
                return null
            }
            baos.write(buffer, 0, read)
        }
        return baos.toByteArray()
    }
}
