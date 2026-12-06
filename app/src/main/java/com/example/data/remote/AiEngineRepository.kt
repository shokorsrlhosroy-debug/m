package com.example.data.remote

import com.example.data.model.AiCodeReviewResult
import com.example.data.model.AiEngine
import com.example.data.model.AiErrorAnalysis
import com.example.data.security.SecretRedactor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class AiVerificationResult(
    val activeModel: String,
    val summary: String
)

class AiEngineRepository(private val client: OkHttpClient = NetworkClient.httpClient) {

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private const val GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta"
        private const val GROQ_BASE = "https://api.groq.com/openai/v1"

        private val GEMINI_PRIORITY = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash-lite",
            "gemini-1.5-flash",
            "gemini-1.5-pro"
        )

        private val GROQ_PRIORITY = listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "openai/gpt-oss-120b",
            "openai/gpt-oss-20b",
            "qwen/qwen3-32b",
            "gemma2-9b-it",
            "mixtral-8x7b-32768"
        )

        private val BLOCKED_GEMINI_TOKENS = listOf(
            "tts", "audio", "image", "imagen", "veo", "embedding",
            "aqa", "bisection", "robotics", "computer-use", "live"
        )

        private val BLOCKED_GROQ_TOKENS = listOf(
            "whisper", "guard", "prompt-guard", "safeguard", "classification",
            "tts", "playai", "orpheus", "embed"
        )

        fun isTextChatGeminiModel(modelId: String): Boolean {
            val lower = modelId.trim().lowercase()
            if (!lower.startsWith("gemini")) return false
            return BLOCKED_GEMINI_TOKENS.none { lower.contains(it) }
        }

        fun isTextChatGroqModel(modelId: String): Boolean {
            val lower = modelId.trim().lowercase()
            if (lower.isEmpty()) return false
            return BLOCKED_GROQ_TOKENS.none { lower.contains(it) }
        }
    }

    suspend fun verifyGeminiKey(apiKey: String): Result<AiVerificationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = apiKey.trim()
            require(clean.isNotEmpty()) { "Gemini API key cannot be empty" }
            val encodedKey = URLEncoder.encode(clean, "UTF-8")
            val req = Request.Builder()
                .url("$GEMINI_BASE/models?key=$encodedKey")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error(SecretRedactor.redact(parseGoogleError(body, resp.code), listOf(clean)))
                }
                val json = JSONObject(body)
                val models = json.optJSONArray("models") ?: JSONArray()
                val usableModels = mutableListOf<String>()
                for (i in 0 until models.length()) {
                    val m = models.getJSONObject(i)
                    val methods = m.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                    val name = m.optString("name").removePrefix("models/")
                    if (methods.contains("generateContent") && isTextChatGeminiModel(name)) {
                        usableModels.add(name)
                    }
                }
                if (usableModels.isEmpty()) error("No text generateContent models accessible for this key.")

                val preferred = GEMINI_PRIORITY.firstOrNull { candidate ->
                    usableModels.any { it.equals(candidate, ignoreCase = true) }
                }?.let { match -> usableModels.first { it.equals(match, ignoreCase = true) } }
                    ?: usableModels.firstOrNull { it.contains("flash", ignoreCase = true) }
                    ?: usableModels.first()

                AiVerificationResult(
                    activeModel = preferred,
                    summary = "Connected • $preferred (${usableModels.size} models)"
                )
            }
        }
    }

    suspend fun verifyGroqKey(apiKey: String): Result<AiVerificationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = apiKey.trim()
            require(clean.isNotEmpty()) { "Groq API key cannot be empty" }
            val req = Request.Builder()
                .url("$GROQ_BASE/models")
                .header("Authorization", "Bearer $clean")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error(SecretRedactor.redact(parseOpenAiStyleError(body, resp.code, "Groq"), listOf(clean)))
                }
                val json = JSONObject(body)
                val data = json.optJSONArray("data") ?: JSONArray()
                val modelIds = mutableListOf<String>()
                for (i in 0 until data.length()) {
                    val id = data.getJSONObject(i).optString("id")
                    if (isTextChatGroqModel(id)) {
                        modelIds.add(id)
                    }
                }
                if (modelIds.isEmpty()) error("No chat completion models available for this Groq API key.")

                val preferred = GROQ_PRIORITY.firstOrNull { candidate ->
                    modelIds.any { it.equals(candidate, ignoreCase = true) }
                }?.let { match -> modelIds.first { it.equals(match, ignoreCase = true) } }
                    ?: modelIds.firstOrNull { it.contains("llama-3.3", ignoreCase = true) }
                    ?: modelIds.firstOrNull { it.contains("llama-3.1", ignoreCase = true) }
                    ?: modelIds.first()

                AiVerificationResult(
                    activeModel = preferred,
                    summary = "Connected • $preferred (${modelIds.size} models)"
                )
            }
        }
    }

    suspend fun analyzeAndFixError(
        engine: AiEngine,
        apiKey: String,
        preferredModel: String?,
        errorLog: String,
        filePath: String? = null,
        sourceCode: String? = null
    ): Result<AiErrorAnalysis> = withContext(Dispatchers.IO) {
        runCatching {
            val prompt = buildString {
                appendLine("You are an expert Android Gradle, Kotlin, Java, XML, Flutter, and Web build engineer inside DroidForge.")
                appendLine("Analyze the following build or compiler error and respond ONLY with a valid JSON object with these exact keys:")
                appendLine("""{"errorSummary":"short 1-line summary","simpleExplanation":"plain-English explanation","suggestedTargetFile":"relative path or null","suggestedLineNumber":12,"stepByStepFix":"clear bulleted steps","correctedCode":"complete corrected file content or null"}""")
                appendLine()
                appendLine("Build/Runtime Error Log:")
                appendLine(errorLog.take(6500))
                if (!filePath.isNullOrBlank()) {
                    appendLine("\nSuspected Target File: $filePath")
                }
                if (!sourceCode.isNullOrBlank()) {
                    appendLine("\nCurrent File Content:")
                    appendLine(sourceCode.take(9000))
                }
            }

            val (rawResponse, modelUsed) = when (engine) {
                AiEngine.GEMINI -> callGeminiWithFallback(apiKey, preferredModel, prompt)
                AiEngine.GROQ -> callGroqWithFallback(apiKey, preferredModel, prompt)
            }

            parseAnalysisJson(engine, modelUsed, rawResponse, filePath)
        }
    }

    suspend fun analyzeCodeFile(
        engine: AiEngine,
        apiKey: String,
        preferredModel: String?,
        filePath: String,
        sourceCode: String,
        questionOrTask: String = "Analyze this file for syntax/compiler errors, Gradle/Android bugs, and provide corrected code if needed."
    ): Result<AiCodeReviewResult> = withContext(Dispatchers.IO) {
        runCatching {
            val prompt = buildString {
                appendLine("You are DroidForge's AI Code Assistant for Android (Kotlin, Java, XML, Gradle).")
                appendLine("Task: $questionOrTask")
                appendLine("Respond ONLY with a valid JSON object matching:")
                appendLine("""{"summary":"short overview","issues":["Line X: issue description"],"explanation":"detailed explanation","correctedCode":"complete corrected file content or null if no fixes needed"}""")
                appendLine("\nFile: $filePath")
                appendLine(sourceCode.take(10000))
            }

            val (rawResponse, modelUsed) = when (engine) {
                AiEngine.GEMINI -> callGeminiWithFallback(apiKey, preferredModel, prompt)
                AiEngine.GROQ -> callGroqWithFallback(apiKey, preferredModel, prompt)
            }

            parseCodeReviewJson(engine, modelUsed, filePath, rawResponse)
        }
    }

    private fun callGeminiWithFallback(apiKey: String, preferredModel: String?, prompt: String): Pair<String, String> {
        val candidates = listOfNotNull(
            preferredModel?.takeIf { isTextChatGeminiModel(it) },
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-2.5-flash-lite",
            "gemini-1.5-flash"
        ).distinct()

        var lastError: Throwable? = null
        for (model in candidates) {
            try {
                return callGeminiSingle(apiKey, model, prompt, forceJsonMime = true) to model
            } catch (e: Throwable) {
                lastError = e
                val msg = e.message.orEmpty()
                if (msg.contains("HTTP 400") || msg.contains("HTTP 404")) {
                    // Retry without responseMimeType in case this model variant dislikes JSON mime
                    val plainRetry = runCatching {
                        callGeminiSingle(apiKey, model, prompt, forceJsonMime = false)
                    }
                    if (plainRetry.isSuccess) {
                        return plainRetry.getOrThrow() to model
                    }
                    continue
                }
                throw e
            }
        }
        throw (lastError ?: IllegalStateException("All Gemini models failed."))
    }

    private fun callGeminiSingle(apiKey: String, model: String, prompt: String, forceJsonMime: Boolean): String {
        val cleanKey = apiKey.trim()
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        val payload = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }
            ))
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                if (forceJsonMime) {
                    put("responseMimeType", "application/json")
                }
            })
        }
        val req = Request.Builder()
            .url("$GEMINI_BASE/models/$model:generateContent?key=$encodedKey")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(SecretRedactor.redact(parseGoogleError(body, resp.code), listOf(cleanKey)))
            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates") ?: error("Empty Gemini response")
            val first = candidates.getJSONObject(0)
            val parts = first.getJSONObject("content").getJSONArray("parts")
            return parts.getJSONObject(0).optString("text")
        }
    }

    private fun callGroqWithFallback(apiKey: String, preferredModel: String?, prompt: String): Pair<String, String> {
        val candidates = listOfNotNull(
            preferredModel?.takeIf { isTextChatGroqModel(it) },
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "gemma2-9b-it"
        ).distinct()

        var lastError: Throwable? = null
        for (model in candidates) {
            try {
                return callGroqSingle(apiKey, model, prompt) to model
            } catch (e: Throwable) {
                lastError = e
                val msg = e.message.orEmpty()
                if (msg.contains("HTTP 400") || msg.contains("HTTP 404")) {
                    continue
                }
                throw e
            }
        }
        throw (lastError ?: IllegalStateException("All Groq models failed."))
    }

    private fun callGroqSingle(apiKey: String, model: String, prompt: String): String {
        val cleanKey = apiKey.trim()
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.2)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", "Return strictly valid JSON matching the requested schema."))
                put(JSONObject().put("role", "user").put("content", prompt))
            })
        }
        val req = Request.Builder()
            .url("$GROQ_BASE/chat/completions")
            .header("Authorization", "Bearer $cleanKey")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(SecretRedactor.redact(parseOpenAiStyleError(body, resp.code, "Groq"), listOf(cleanKey)))
            val json = JSONObject(body)
            val choices = json.optJSONArray("choices") ?: error("Empty Groq response")
            return choices.getJSONObject(0).getJSONObject("message").optString("content")
        }
    }

    private fun extractJsonObject(rawText: String): JSONObject? {
        val cleaned = rawText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val jsonStart = cleaned.indexOf('{')
        val jsonEnd = cleaned.lastIndexOf('}')
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            return runCatching { JSONObject(cleaned.substring(jsonStart, jsonEnd + 1)) }.getOrNull()
        }
        return null
    }

    private fun parseAnalysisJson(
        engine: AiEngine,
        modelUsed: String,
        rawText: String,
        fallbackPath: String?
    ): AiErrorAnalysis {
        val obj = extractJsonObject(rawText)
        if (obj != null) {
            val targetFile = obj.optString("suggestedTargetFile")
                .takeIf { it.isNotBlank() && it != "null" } ?: fallbackPath
            val lineNum = obj.optInt("suggestedLineNumber", -1).takeIf { it > 0 }
            val corrected = obj.optString("correctedCode")
                .takeIf { it.isNotBlank() && it != "null" }
            return AiErrorAnalysis(
                engine = engine,
                modelUsed = modelUsed,
                errorSummary = obj.optString("errorSummary").ifBlank { "Build / Compilation Error Detected" },
                simpleExplanation = obj.optString("simpleExplanation").ifBlank { rawText.trim() },
                suggestedTargetFile = targetFile,
                suggestedLineNumber = lineNum,
                correctedCode = corrected,
                stepByStepFix = obj.optString("stepByStepFix").ifBlank { "Review and apply the suggested patch." },
                isApplied = false,
                isVerified = false
            )
        }
        return AiErrorAnalysis(
            engine = engine,
            modelUsed = modelUsed,
            errorSummary = "AI Analysis Completed",
            simpleExplanation = rawText.trim(),
            suggestedTargetFile = fallbackPath,
            suggestedLineNumber = null,
            correctedCode = null,
            stepByStepFix = "Apply the recommended changes above, then rebuild to verify.",
            isApplied = false,
            isVerified = false
        )
    }

    private fun parseCodeReviewJson(
        engine: AiEngine,
        modelUsed: String,
        filePath: String,
        rawText: String
    ): AiCodeReviewResult {
        val obj = extractJsonObject(rawText)
        if (obj != null) {
            val issuesArr = obj.optJSONArray("issues") ?: JSONArray()
            val issues = List(issuesArr.length()) { idx -> issuesArr.optString(idx) }.filter { it.isNotBlank() }
            val corrected = obj.optString("correctedCode").takeIf { it.isNotBlank() && it != "null" }
            return AiCodeReviewResult(
                engine = engine,
                modelUsed = modelUsed,
                filePath = filePath,
                summary = obj.optString("summary").ifBlank { "Code analysis completed" },
                issues = issues,
                explanation = obj.optString("explanation").ifBlank { rawText.trim() },
                correctedCode = corrected
            )
        }
        return AiCodeReviewResult(
            engine = engine,
            modelUsed = modelUsed,
            filePath = filePath,
            summary = "AI Code Review",
            issues = emptyList(),
            explanation = rawText.trim(),
            correctedCode = null
        )
    }

    private fun parseGoogleError(body: String, code: Int): String {
        runCatching {
            val err = JSONObject(body).optJSONObject("error")
            val msg = err?.optString("message").orEmpty()
            if (msg.isNotBlank()) return "Gemini HTTP $code: $msg"
        }
        return "Gemini verification failed (HTTP $code)"
    }

    private fun parseOpenAiStyleError(body: String, code: Int, provider: String): String {
        runCatching {
            val err = JSONObject(body).optJSONObject("error")
            val msg = err?.optString("message").orEmpty()
            if (msg.isNotBlank()) return "$provider HTTP $code: $msg"
        }
        return "$provider verification failed (HTTP $code)"
    }
}
