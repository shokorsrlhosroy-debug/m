package com.example.data.security

object SecretRedactor {

    private val PATTERNS = listOf(
        Regex("ghp_[A-Za-z0-9_]{10,}"),
        Regex("github_pat_[A-Za-z0-9_]{10,}"),
        Regex("gho_[A-Za-z0-9_]{10,}"),
        Regex("ghu_[A-Za-z0-9_]{10,}"),
        Regex("ghs_[A-Za-z0-9_]{10,}"),
        Regex("AIza[0-9A-Za-z\\-_]{16,}"),
        Regex("gsk_[A-Za-z0-9]{16,}"),
        Regex("(?i)(Authorization:\\s*Bearer\\s+)[^\\s\\r\\n]+"),
        Regex("(?i)(storePassword|keyPassword|STORE_PASSWORD|KEY_PASSWORD|api_key|apiKey|token)\\s*[:=]\\s*[^\\s,;\\r\\n]+")
    )

    fun redact(text: String, knownSecrets: Collection<String> = emptyList()): String {
        if (text.isEmpty()) return text
        var result = text
        for (secret in knownSecrets) {
            val clean = secret.trim()
            if (clean.length >= 6) {
                result = result.replace(clean, "[REDACTED]")
            }
        }
        PATTERNS.forEachIndexed { idx, regex ->
            result = when (idx) {
                7 -> regex.replace(result) { mr -> "${mr.groupValues[1]}[REDACTED]" }
                8 -> regex.replace(result) { mr -> "${mr.groupValues[1]}=[REDACTED]" }
                else -> regex.replace(result, "[REDACTED]")
            }
        }
        return result
    }

    fun redactLines(lines: List<String>, knownSecrets: Collection<String> = emptyList()): List<String> =
        lines.map { redact(it, knownSecrets) }
}
