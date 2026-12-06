package com.example.data.remote

import android.util.Base64
import com.example.data.model.GitHubArtifact
import com.example.data.model.GitHubJobDetail
import com.example.data.model.GitHubJobStep
import com.example.data.model.GitHubRepoSummary
import com.example.data.model.GitHubWorkflowRun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class RepoContentEntry(
    val name: String,
    val path: String,
    val type: String, // "file" or "dir"
    val sha: String,
    val size: Long
)

data class GitHubVerificationResult(
    val username: String,
    val scopes: String
)

class GitHubRepository(private val client: OkHttpClient = NetworkClient.httpClient) {

    companion object {
        private const val BASE_URL = "https://api.github.com"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    private fun baseRequest(url: String, token: String): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${token.trim()}")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "DroidForge-Android")

    private fun extractErrorMessage(body: String?, code: Int): String {
        if (!body.isNullOrBlank()) {
            runCatching {
                val json = JSONObject(body)
                val msg = json.optString("message")
                if (msg.isNotBlank()) return "HTTP $code: $msg"
            }
        }
        return "GitHub API error (HTTP $code)"
    }

    suspend fun verifyToken(token: String): Result<GitHubVerificationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = token.trim()
            require(clean.isNotEmpty()) { "Token cannot be empty" }
            val req = baseRequest("$BASE_URL/user", clean).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error(extractErrorMessage(body, resp.code))
                }
                val json = JSONObject(body)
                val login = json.optString("login").ifBlank { "authenticated-user" }
                val rawScopes = resp.header("X-OAuth-Scopes")?.trim().orEmpty()
                val scopesLabel = if (rawScopes.isNotEmpty()) rawScopes else "fine-grained / token-scoped"
                GitHubVerificationResult(username = login, scopes = scopesLabel)
            }
        }
    }

    suspend fun listRepositories(token: String): Result<List<GitHubRepoSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = baseRequest("$BASE_URL/user/repos?sort=updated&per_page=30&affiliation=owner,collaborator", token)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val arr = JSONArray(body)
                List(arr.length()) { idx ->
                    val item = arr.getJSONObject(idx)
                    val ownerObj = item.getJSONObject("owner")
                    GitHubRepoSummary(
                        id = item.optLong("id"),
                        name = item.optString("name"),
                        fullName = item.optString("full_name"),
                        owner = ownerObj.optString("login"),
                        isPrivate = item.optBoolean("private"),
                        defaultBranch = item.optString("default_branch", "main"),
                        htmlUrl = item.optString("html_url")
                    )
                }
            }
        }
    }

    suspend fun createRepository(
        token: String,
        name: String,
        description: String,
        isPrivate: Boolean = false
    ): Result<GitHubRepoSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("name", name.trim())
                put("description", description)
                put("private", isPrivate)
                put("auto_init", true)
            }
            val req = baseRequest("$BASE_URL/user/repos", token)
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val item = JSONObject(body)
                val ownerObj = item.getJSONObject("owner")
                GitHubRepoSummary(
                    id = item.optLong("id"),
                    name = item.optString("name"),
                    fullName = item.optString("full_name"),
                    owner = ownerObj.optString("login"),
                    isPrivate = item.optBoolean("private"),
                    defaultBranch = item.optString("default_branch", "main"),
                    htmlUrl = item.optString("html_url")
                )
            }
        }
    }

    suspend fun listRepoContents(
        token: String,
        owner: String,
        repo: String,
        path: String = ""
    ): Result<List<RepoContentEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trimStart('/')
            val url = if (cleanPath.isEmpty()) {
                "$BASE_URL/repos/$owner/$repo/contents"
            } else {
                "$BASE_URL/repos/$owner/$repo/contents/$cleanPath"
            }
            val req = baseRequest(url, token).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val trimmed = body.trim()
                if (trimmed.startsWith("[")) {
                    val arr = JSONArray(trimmed)
                    List(arr.length()) { idx ->
                        val o = arr.getJSONObject(idx)
                        RepoContentEntry(
                            name = o.optString("name"),
                            path = o.optString("path"),
                            type = o.optString("type"),
                            sha = o.optString("sha"),
                            size = o.optLong("size")
                        )
                    }.sortedWith(compareBy<RepoContentEntry> { it.type != "dir" }.thenBy { it.name.lowercase() })
                } else {
                    val o = JSONObject(trimmed)
                    listOf(
                        RepoContentEntry(
                            name = o.optString("name"),
                            path = o.optString("path"),
                            type = o.optString("type"),
                            sha = o.optString("sha"),
                            size = o.optLong("size")
                        )
                    )
                }
            }
        }
    }

    suspend fun getFileContent(
        token: String,
        owner: String,
        repo: String,
        path: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trimStart('/')
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/contents/$cleanPath", token).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val json = JSONObject(body)
                val sha = json.optString("sha")
                val encoded = json.optString("content").replace("\n", "")
                val decoded = String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
                decoded to sha
            }
        }
    }

    suspend fun putFileContent(
        token: String,
        owner: String,
        repo: String,
        path: String,
        bytes: ByteArray,
        commitMessage: String,
        branch: String = "main",
        knownSha: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trimStart('/')
            val shaToUse = knownSha ?: fetchExistingSha(token, owner, repo, cleanPath)
            val payload = JSONObject().apply {
                put("message", commitMessage)
                put("content", Base64.encodeToString(bytes, Base64.NO_WRAP))
                put("branch", branch)
                if (!shaToUse.isNullOrBlank()) {
                    put("sha", shaToUse)
                }
            }
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/contents/$cleanPath", token)
                .put(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val json = JSONObject(body)
                json.optJSONObject("content")?.optString("sha").orEmpty()
            }
        }
    }

    private fun fetchExistingSha(token: String, owner: String, repo: String, path: String): String? =
        runCatching {
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/contents/$path", token).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = JSONObject(resp.body?.string().orEmpty())
                json.optString("sha").ifBlank { null }
            }
        }.getOrNull()

    suspend fun uploadProjectDirectory(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        rootDir: File,
        onProgress: (Int, Int, String) -> Unit
    ): Result<Int> = pushProjectAtomicCommit(token, owner, repo, branch, rootDir, onProgress)

    suspend fun pushProjectAtomicCommit(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        rootDir: File,
        onProgress: (Int, Int, String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val filesToUpload = rootDir.walkTopDown()
                .filter { it.isFile }
                .filter { file ->
                    val rel = file.relativeTo(rootDir).path.replace('\\', '/')
                    !rel.startsWith(".git/") &&
                        !rel.startsWith("build/") &&
                        !rel.contains("/build/") &&
                        !rel.startsWith(".gradle/") &&
                        file.length() <= 2_500_000L
                }
                .toList()

            require(filesToUpload.isNotEmpty()) { "No project files found to upload." }

            // 1. Resolve current branch HEAD commit SHA & tree SHA (retry briefly for newly created repos)
            var baseCommitSha: String? = null
            for (attempt in 1..4) {
                val refReq = baseRequest("$BASE_URL/repos/$owner/$repo/git/ref/heads/$branch", token).get().build()
                client.newCall(refReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        baseCommitSha = json.optJSONObject("object")?.optString("sha")?.ifBlank { null }
                    }
                }
                if (baseCommitSha != null) break
                delay(700L * attempt)
            }
            val parentCommitSha = baseCommitSha ?: error("Could not resolve branch '$branch' on $owner/$repo.")

            val baseTreeSha = client.newCall(
                baseRequest("$BASE_URL/repos/$owner/$repo/git/commits/$parentCommitSha", token).get().build()
            ).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                JSONObject(body).optJSONObject("tree")?.optString("sha")
                    ?: error("Missing base tree SHA.")
            }

            // 2. Create Git blobs for each file
            val treeArray = JSONArray()
            val total = filesToUpload.size
            filesToUpload.forEachIndexed { index, file ->
                val relPath = file.relativeTo(rootDir).path.replace('\\', '/')
                onProgress(index + 1, total, relPath)
                val blobPayload = JSONObject().apply {
                    put("content", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
                    put("encoding", "base64")
                }
                val blobSha = client.newCall(
                    baseRequest("$BASE_URL/repos/$owner/$repo/git/blobs", token)
                        .post(blobPayload.toString().toRequestBody(JSON_MEDIA))
                        .build()
                ).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                    JSONObject(body).optString("sha")
                }

                treeArray.put(
                    JSONObject().apply {
                        put("path", relPath)
                        put("mode", "100644")
                        put("type", "blob")
                        put("sha", blobSha)
                    }
                )
            }

            // 3. Create single Git tree
            val treePayload = JSONObject().apply {
                put("base_tree", baseTreeSha)
                put("tree", treeArray)
            }
            val newTreeSha = client.newCall(
                baseRequest("$BASE_URL/repos/$owner/$repo/git/trees", token)
                    .post(treePayload.toString().toRequestBody(JSON_MEDIA))
                    .build()
            ).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                JSONObject(body).optString("sha")
            }

            // 4. Create single atomic commit
            val commitPayload = JSONObject().apply {
                put("message", "DroidForge: atomic project upload ($total files)")
                put("tree", newTreeSha)
                put("parents", JSONArray().put(parentCommitSha))
            }
            val newCommitSha = client.newCall(
                baseRequest("$BASE_URL/repos/$owner/$repo/git/commits", token)
                    .post(commitPayload.toString().toRequestBody(JSON_MEDIA))
                    .build()
            ).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                JSONObject(body).optString("sha")
            }

            // 5. Fast-forward branch ref
            val updateRefPayload = JSONObject().apply {
                put("sha", newCommitSha)
                put("force", true)
            }
            client.newCall(
                baseRequest("$BASE_URL/repos/$owner/$repo/git/refs/heads/$branch", token)
                    .patch(updateRefPayload.toString().toRequestBody(JSON_MEDIA))
                    .build()
            ).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
            }

            total
        }
    }

    suspend fun triggerWorkflow(
        token: String,
        owner: String,
        repo: String,
        workflowFile: String = "droidforge-build.yml",
        ref: String = "main"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply { put("ref", ref) }
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/actions/workflows/$workflowFile/dispatches", token)
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
            }
        }
    }

    suspend fun listWorkflowRuns(
        token: String,
        owner: String,
        repo: String
    ): Result<List<GitHubWorkflowRun>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/actions/runs?per_page=10", token)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val json = JSONObject(body)
                val runs = json.optJSONArray("workflow_runs") ?: JSONArray()
                List(runs.length()) { idx ->
                    val r = runs.getJSONObject(idx)
                    GitHubWorkflowRun(
                        id = r.optLong("id"),
                        name = r.optString("name", "Build APK"),
                        status = r.optString("status"),
                        conclusion = if (r.isNull("conclusion")) null else r.optString("conclusion"),
                        htmlUrl = r.optString("html_url"),
                        createdAt = r.optString("created_at")
                    )
                }
            }
        }
    }

    suspend fun getRunArtifacts(
        token: String,
        owner: String,
        repo: String,
        runId: Long
    ): Result<List<GitHubArtifact>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/actions/runs/$runId/artifacts", token)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val arr = JSONObject(body).optJSONArray("artifacts") ?: JSONArray()
                List(arr.length()) { idx ->
                    val a = arr.getJSONObject(idx)
                    GitHubArtifact(
                        id = a.optLong("id"),
                        name = a.optString("name"),
                        sizeInBytes = a.optLong("size_in_bytes"),
                        downloadUrl = a.optString("archive_download_url")
                    )
                }
            }
        }
    }

    suspend fun getWorkflowRunJobs(
        token: String,
        owner: String,
        repo: String,
        runId: Long
    ): Result<List<GitHubJobDetail>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/actions/runs/$runId/jobs", token)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val jobs = JSONObject(body).optJSONArray("jobs") ?: JSONArray()
                List(jobs.length()) { i ->
                    val job = jobs.getJSONObject(i)
                    val stepsArr = job.optJSONArray("steps") ?: JSONArray()
                    val steps = List(stepsArr.length()) { s ->
                        val step = stepsArr.getJSONObject(s)
                        GitHubJobStep(
                            number = step.optInt("number"),
                            name = step.optString("name"),
                            status = step.optString("status"),
                            conclusion = if (step.isNull("conclusion")) null else step.optString("conclusion")
                        )
                    }
                    GitHubJobDetail(
                        id = job.optLong("id"),
                        name = job.optString("name"),
                        status = job.optString("status"),
                        conclusion = if (job.isNull("conclusion")) null else job.optString("conclusion"),
                        steps = steps
                    )
                }
            }
        }
    }

    suspend fun downloadAndExtractApkArtifact(
        token: String,
        downloadUrl: String,
        destDir: File,
        fallbackName: String = "droidforge-app-debug.apk"
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            destDir.mkdirs()
            val noRedirectClient = client.newBuilder().followRedirects(false).build()
            val firstReq = baseRequest(downloadUrl, token).get().build()
            val signedUrl = noRedirectClient.newCall(firstReq).execute().use { resp ->
                if (resp.code in 300..399) {
                    resp.header("Location") ?: error("Missing artifact redirect URL.")
                } else if (resp.isSuccessful) {
                    downloadUrl
                } else {
                    error(extractErrorMessage(resp.body?.string(), resp.code))
                }
            }

            // Download from pre-signed URL WITHOUT Authorization header
            val dlReq = Request.Builder().url(signedUrl).get().build()
            val zipFile = File(destDir, "artifact_${System.currentTimeMillis()}.zip")
            client.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Artifact download failed (HTTP ${resp.code})")
                val stream = resp.body?.byteStream() ?: error("Empty artifact body")
                FileOutputStream(zipFile).use { fos -> stream.copyTo(fos) }
            }

            var extractedApk: File? = null
            ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                        val outName = entry.name.substringAfterLast('/').ifBlank { fallbackName }
                        val outFile = File(destDir, outName)
                        FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                        extractedApk = outFile
                        break
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            zipFile.delete()
            extractedApk ?: error("No .apk file found inside downloaded GitHub artifact ZIP.")
        }
    }

    suspend fun getFailedJobLogSnippet(
        token: String,
        owner: String,
        repo: String,
        runId: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = baseRequest("$BASE_URL/repos/$owner/$repo/actions/runs/$runId/jobs", token)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(extractErrorMessage(body, resp.code))
                val jobs = JSONObject(body).optJSONArray("jobs") ?: JSONArray()
                val sb = StringBuilder()
                var failedJobId: Long? = null
                for (i in 0 until jobs.length()) {
                    val job = jobs.getJSONObject(i)
                    val conclusion = job.optString("conclusion")
                    if (conclusion == "failure" || failedJobId == null) {
                        if (conclusion == "failure") failedJobId = job.optLong("id")
                        sb.appendLine("Job: ${job.optString("name")} [$conclusion]")
                        val steps = job.optJSONArray("steps") ?: JSONArray()
                        for (s in 0 until steps.length()) {
                            val step = steps.getJSONObject(s)
                            if (step.optString("conclusion") == "failure") {
                                sb.appendLine("Failed Step #${step.optInt("number")}: ${step.optString("name")}")
                            }
                        }
                    }
                }
                if (failedJobId != null) {
                    val logReq = baseRequest("$BASE_URL/repos/$owner/$repo/actions/jobs/$failedJobId/logs", token)
                        .get()
                        .build()
                    runCatching {
                        client.newCall(logReq).execute().use { logResp ->
                            if (logResp.isSuccessful) {
                                val rawLog = logResp.body?.string().orEmpty()
                                val cleanedLines = rawLog.lines().filterNot { line ->
                                    val lower = line.lowercase()
                                    val isErrorLine = lower.contains("error") || lower.contains("failed") || lower.contains("exception")
                                    !isErrorLine && (
                                        lower.contains("mips grants recipient") ||
                                            lower.contains("royalty-free, personal") ||
                                            lower.contains("nonexclusive license") ||
                                            lower.contains("evaluation software") ||
                                            lower.contains("software license agreement") ||
                                            lower.contains("---------------------------------------") ||
                                            lower.contains("accept? (y/n)")
                                        )
                                }
                                val errorHighlights = cleanedLines.filter { line ->
                                    val lower = line.lowercase()
                                    lower.contains("##[error]") ||
                                        lower.contains("failure:") ||
                                        lower.contains("execution failed") ||
                                        lower.contains(": error:") ||
                                        lower.contains("e: ") ||
                                        lower.contains("aapt:") ||
                                        lower.contains("could not ") ||
                                        lower.contains("exception") ||
                                        lower.contains("exit code")
                                }.takeLast(40)
                                val tail = cleanedLines.takeLast(70)
                                sb.appendLine("\n--- Job Error Highlights & Log Tail ---")
                                val combined = (errorHighlights + tail).distinct()
                                sb.appendLine(combined.joinToString("\n"))
                            }
                        }
                    }
                }
                sb.toString().ifBlank { "No failed job details returned for run #$runId." }
            }
        }
    }
}
