package com.example.domain

import com.example.data.model.StructuredBuildError

object ErrorLogParser {

    // Matches: e: file:///path/to/File.kt:42:13 Unresolved reference: foo
    private val KOTLINC_REGEX = Regex("""^(e|w):\s*(?:file://)?([^\s:]+\.kts?):(\d+):(?:(\d+)(?::|\s))?\s*(.+)$""")

    // Matches: /path/to/File.java:27: error: ';' expected
    private val JAVAC_REGEX = Regex("""^([^\s:]+\.java):(\d+):\s*(error|warning):\s*(.+)$""")

    // Matches: AndroidManifest.xml:12:5-18:10 Error: ...  OR  res/layout/main.xml:15: AAPT: error: ...
    private val AAPT_XML_REGEX = Regex("""^([^\s:]+\.xml):(\d+)(?::(\d+))?[^:]*:\s*(?:AAPT:\s*)?(?:error|Error|warning|Warning)?:?\s*(.+)$""")

    // Matches: Build file '.../build.gradle.kts' line: 24
    private val GRADLE_LINE_REGEX = Regex("""Build file\s+['"]([^'"]+)['"]\s+line:\s*(\d+)""")

    // Matches: path/file.ext:line: message (generic)
    private val GENERIC_FILE_LINE_REGEX = Regex("""^([^\s:]+\.(?:kt|kts|java|xml|gradle|dart|html|js)):(\d+)(?::(\d+))?:\s*(.+)$""")

    fun parseErrors(rawLog: String, projectRootPath: String? = null): List<StructuredBuildError> {
        val results = mutableListOf<StructuredBuildError>()
        val seen = HashSet<String>()
        val lines = rawLog.lines()

        lines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            fun normalizePath(rawPath: String): String {
                val unix = rawPath.replace('\\', '/')
                if (!projectRootPath.isNullOrBlank()) {
                    val rootUnix = projectRootPath.replace('\\', '/').trimEnd('/') + "/"
                    val idxRoot = unix.indexOf(rootUnix)
                    if (idxRoot >= 0) return unix.substring(idxRoot + rootUnix.length)
                }
                val appIdx = unix.indexOf("/app/")
                if (appIdx >= 0) return unix.substring(appIdx + 1)
                return unix.trimStart('/')
            }

            fun addUnique(err: StructuredBuildError) {
                val key = "${err.filePath}:${err.lineNumber}:${err.message}"
                if (seen.add(key)) results.add(err)
            }

            KOTLINC_REGEX.find(trimmed)?.let { m ->
                val sev = if (m.groupValues[1] == "w") "WARNING" else "ERROR"
                addUnique(
                    StructuredBuildError(
                        filePath = normalizePath(m.groupValues[2]),
                        lineNumber = m.groupValues[3].toIntOrNull(),
                        columnNumber = m.groupValues[4].toIntOrNull(),
                        severity = sev,
                        message = m.groupValues[5].trim(),
                        rawLine = trimmed
                    )
                )
                return@forEachIndexed
            }

            JAVAC_REGEX.find(trimmed)?.let { m ->
                val sev = if (m.groupValues[3].equals("warning", true)) "WARNING" else "ERROR"
                addUnique(
                    StructuredBuildError(
                        filePath = normalizePath(m.groupValues[1]),
                        lineNumber = m.groupValues[2].toIntOrNull(),
                        severity = sev,
                        message = m.groupValues[4].trim(),
                        rawLine = trimmed
                    )
                )
                return@forEachIndexed
            }

            AAPT_XML_REGEX.find(trimmed)?.let { m ->
                addUnique(
                    StructuredBuildError(
                        filePath = normalizePath(m.groupValues[1]),
                        lineNumber = m.groupValues[2].toIntOrNull(),
                        columnNumber = m.groupValues[3].toIntOrNull(),
                        severity = if (trimmed.contains("warning", true)) "WARNING" else "ERROR",
                        message = m.groupValues[4].trim(),
                        rawLine = trimmed
                    )
                )
                return@forEachIndexed
            }

            GRADLE_LINE_REGEX.find(trimmed)?.let { m ->
                val nextMsg = lines.getOrNull(idx + 1)?.trim().orEmpty().ifBlank { trimmed }
                addUnique(
                    StructuredBuildError(
                        filePath = normalizePath(m.groupValues[1]),
                        lineNumber = m.groupValues[2].toIntOrNull(),
                        severity = "ERROR",
                        message = nextMsg,
                        rawLine = trimmed
                    )
                )
                return@forEachIndexed
            }

            GENERIC_FILE_LINE_REGEX.find(trimmed)?.let { m ->
                addUnique(
                    StructuredBuildError(
                        filePath = normalizePath(m.groupValues[1]),
                        lineNumber = m.groupValues[2].toIntOrNull(),
                        columnNumber = m.groupValues[3].toIntOrNull(),
                        severity = if (trimmed.contains("warn", true)) "WARNING" else "ERROR",
                        message = m.groupValues[4].trim(),
                        rawLine = trimmed
                    )
                )
            }
        }

        return results
    }
}
