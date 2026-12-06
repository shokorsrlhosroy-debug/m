package com.example.domain

import android.content.Context
import com.example.data.model.BuildMode
import com.example.data.model.BuildVariant
import com.example.data.model.GradleConfig
import com.example.data.model.ImportedProject
import com.example.data.model.LocalCompileReport
import com.example.data.model.ProjectType
import com.example.data.model.SdkConfig
import com.example.data.model.SigningConfig
import com.example.data.model.StructuredBuildError
import com.example.data.security.SecretRedactor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xml.sax.SAXParseException
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

object LocalBuildCompiler {

    fun runPreCompileCheck(project: ImportedProject): LocalCompileReport {
        val logs = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val structured = mutableListOf<StructuredBuildError>()
        val root = File(project.rootDirPath)

        logs.add("[COMPILE] Starting DroidForge pre-compile check for '${project.name}' (${project.type.badge})")
        if (!root.exists()) {
            val msg = "Project root directory does not exist on disk."
            errors.add(msg)
            structured.add(StructuredBuildError(filePath = project.name, lineNumber = 1, severity = "ERROR", message = msg))
            logs.add("[ERROR] Project root missing: ${project.rootDirPath}")
            return LocalCompileReport(false, logs, errors, warnings, structured)
        }

        when (project.type) {
            ProjectType.ANDROID_GRADLE, ProjectType.WEBSITE_WRAPPER -> {
                checkAndroidProject(root, project, logs, errors, warnings, structured)
            }
            ProjectType.FLUTTER -> {
                checkFlutterProject(root, logs, errors, warnings, structured)
            }
            ProjectType.WEB_HTML -> {
                checkWebProject(root, project, logs, errors, warnings, structured)
            }
            ProjectType.GENERIC_CODE -> {
                val warn = "No build.gradle or pubspec.yaml detected. Wrap as HTML/Android or add Gradle config before APK compilation."
                warnings.add(warn)
                logs.add("[WARN] $warn")
                checkKotlinJavaSyntax(root, project, logs, errors, structured)
            }
        }

        val passed = errors.isEmpty()
        if (passed) {
            logs.add("[OK] Pre-compile static verification passed (${warnings.size} warning(s)).")
        } else {
            logs.add("[FAILED] Found ${errors.size} compile blocker(s). Inspect file & line numbers or run AI Error Fixer.")
        }
        return LocalCompileReport(
            passed = passed,
            logs = logs,
            errors = errors,
            warnings = warnings,
            structuredErrors = structured
        )
    }

    suspend fun executeLocalBuild(
        context: Context,
        project: ImportedProject,
        sdkConfig: SdkConfig,
        gradleConfig: GradleConfig,
        signingConfig: SigningConfig,
        signingPasswords: Pair<String, String>?,
        variant: BuildVariant,
        activeSecrets: List<String> = emptyList(),
        onLogLine: (String) -> Unit = {}
    ): LocalCompileReport = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val structured = mutableListOf<StructuredBuildError>()

        fun emit(line: String) {
            val clean = SecretRedactor.redact(line, activeSecrets)
            logs.add(clean)
            onLogLine(clean)
        }

        // 1. Hardware Resource Management
        val hw = DeviceResourceMonitor.capture(context)
        val effectiveHeap = if (gradleConfig.autoTuneResources) hw.recommendedHeapMb else gradleConfig.maxHeapMb
        val effectiveWorkers = if (gradleConfig.autoTuneResources) hw.recommendedWorkers else 2
        emit("[HW] Device RAM: ${hw.availableRamMb}MB free / ${hw.totalRamMb}MB total • CPU: ${hw.cpuCores} cores (${hw.supportedAbis.firstOrNull() ?: "arm64"}) • Storage: ${hw.availableStorageMb}MB free")
        emit("[HW] Resource Manager assigned JVM Heap -Xmx${effectiveHeap}m, --max-workers=$effectiveWorkers")

        if (hw.availableStorageMb in 1..250) {
            warnings.add("Low internal storage (${hw.availableStorageMb}MB free). Gradle builds typically require >500MB free space.")
            emit("[WARN] Low internal storage (${hw.availableStorageMb}MB free)")
        }
        if (hw.lowMemory) {
            warnings.add("Device reports low memory pressure; build concurrency throttled to 1 worker.")
            emit("[WARN] Low memory state active; throttling worker threads.")
        }

        // 2. Real Toolchain & SDK Audit
        emit("[SDK] Auditing Android SDK, JDK, Build Tools (${sdkConfig.buildToolsVersion}), and Gradle...")
        val toolchain = ToolchainManager.auditToolchain(context, sdkConfig)
        toolchain.components.forEach { comp ->
            val tag = if (comp.isAvailable) "[SDK-OK]" else if (comp.isRequired) "[SDK-MISSING]" else "[SDK-OPT]"
            emit("$tag ${comp.name}: ${comp.versionOrNote}")
        }

        // 3. Static Diagnostics (XML, Gradle, Kotlin/Java line checks)
        val staticReport = runPreCompileCheck(project)
        staticReport.logs.forEach { emit(it) }
        errors.addAll(staticReport.errors)
        warnings.addAll(staticReport.warnings)
        structured.addAll(staticReport.structuredErrors)

        if (!staticReport.passed) {
            emit("[FAILED] Local build aborted due to ${staticReport.errors.size} source/manifest error(s).")
            return@withContext LocalCompileReport(
                passed = false,
                logs = logs,
                errors = errors,
                warnings = warnings,
                structuredErrors = structured,
                toolchainReport = toolchain,
                apkProducedPath = null,
                buildModeUsed = BuildMode.LOCAL,
                variant = variant
            )
        }

        if (!toolchain.isReadyForLocalApkBuild) {
            val missingMsg = "Local APK compilation cannot run: Missing ${toolchain.missingRequired.joinToString(", ")}. " +
                "Configure a valid Android SDK & JDK path in Settings -> Android SDK Configuration, or switch to GitHub Actions Cloud Build."
            errors.add(missingMsg)
            structured.add(
                StructuredBuildError(
                    filePath = "Settings/AndroidSDK",
                    lineNumber = null,
                    severity = "ERROR",
                    message = missingMsg
                )
            )
            emit("[FAILED] $missingMsg")
            return@withContext LocalCompileReport(
                passed = false,
                logs = logs,
                errors = errors,
                warnings = warnings,
                structuredErrors = structured,
                toolchainReport = toolchain,
                apkProducedPath = null,
                buildModeUsed = BuildMode.LOCAL,
                variant = variant
            )
        }

        // 4. Execute Real Gradle Build Process when local SDK & Build Tools are present
        val rootDir = File(project.rootDirPath)
        val gradlewFile = File(rootDir, "gradlew")
        val gradleExec = toolchain.components.firstOrNull { it.name == "Gradle CLI" && it.isAvailable }?.executableOrPath
        val command = mutableListOf<String>()

        if (gradlewFile.exists() && gradlewFile.canExecute()) {
            command.add(gradlewFile.absolutePath)
        } else if (gradleExec != null) {
            command.add(gradleExec)
        } else {
            val msg = "Neither executable ./gradlew nor local 'gradle' CLI was found."
            errors.add(msg)
            emit("[FAILED] $msg")
            return@withContext LocalCompileReport(
                passed = false,
                logs = logs,
                errors = errors,
                warnings = warnings,
                structuredErrors = structured,
                toolchainReport = toolchain,
                apkProducedPath = null,
                buildModeUsed = BuildMode.LOCAL,
                variant = variant
            )
        }

        command.add(variant.gradleTask)
        command.add(if (gradleConfig.daemonEnabled) "--daemon" else "--no-daemon")
        command.add("--max-workers=$effectiveWorkers")
        command.add("-Dorg.gradle.jvmargs=-Xmx${effectiveHeap}m")
        if (gradleConfig.offlineMode) command.add("--offline")
        if (gradleConfig.parallelBuild) command.add("--parallel")
        command.add("--stacktrace")

        if (variant == BuildVariant.RELEASE && signingConfig.useCustomReleaseKeystore && signingConfig.keystorePath.isNotBlank()) {
            if (signingPasswords == null) {
                val msg = "Release signing is enabled but keystore passwords are not configured in Settings -> Signing Configuration."
                errors.add(msg)
                emit("[FAILED] $msg")
                return@withContext LocalCompileReport(
                    passed = false,
                    logs = logs,
                    errors = errors,
                    warnings = warnings,
                    structuredErrors = structured,
                    toolchainReport = toolchain,
                    apkProducedPath = null,
                    buildModeUsed = BuildMode.LOCAL,
                    variant = variant
                )
            }
            command.add("-Pandroid.injected.signing.store.file=${signingConfig.keystorePath}")
            command.add("-Pandroid.injected.signing.store.password=${signingPasswords.first}")
            command.add("-Pandroid.injected.signing.key.alias=${signingConfig.keyAlias}")
            command.add("-Pandroid.injected.signing.key.password=${signingPasswords.second}")
        }

        emit("[GRADLE] Executing ${variant.gradleTask} (${variant.label} mode)...")

        val rawOutput = StringBuilder()
        val exitCode = runCatching {
            val pb = ProcessBuilder(command).directory(rootDir).redirectErrorStream(true)
            val env = pb.environment()
            if (sdkConfig.sdkPath.isNotBlank()) {
                env["ANDROID_SDK_ROOT"] = sdkConfig.sdkPath
                env["ANDROID_HOME"] = sdkConfig.sdkPath
            }
            if (sdkConfig.jdkPath.isNotBlank()) {
                env["JAVA_HOME"] = sdkConfig.jdkPath
            }
            val proc = pb.start()
            proc.inputStream.bufferedReader().useLines { linesSeq ->
                linesSeq.forEach { rawLine ->
                    val redacted = SecretRedactor.redact(rawLine, activeSecrets)
                    rawOutput.appendLine(redacted)
                    emit(redacted)
                }
            }
            proc.waitFor()
        }.getOrElse { ex ->
            val errMsg = "Failed to start local Gradle process: ${ex.message}"
            errors.add(errMsg)
            emit("[ERROR] $errMsg")
            -1
        }

        val parsed = ErrorLogParser.parseErrors(rawOutput.toString(), rootDir.absolutePath)
        structured.addAll(parsed)
        parsed.filter { it.severity == "ERROR" }.forEach { err ->
            val loc = if (err.lineNumber != null) "${err.filePath}:${err.lineNumber}" else err.filePath
            errors.add("$loc: ${err.message}")
        }

        if (exitCode != 0) {
            if (errors.isEmpty()) {
                errors.add("Gradle exited with code $exitCode.")
            }
            emit("[FAILED] Local build failed with exit code $exitCode.")
            return@withContext LocalCompileReport(
                passed = false,
                logs = logs,
                errors = errors,
                warnings = warnings,
                structuredErrors = structured,
                toolchainReport = toolchain,
                apkProducedPath = null,
                buildModeUsed = BuildMode.LOCAL,
                variant = variant
            )
        }

        // 5. Verify a REAL APK file actually exists on disk before declaring success
        val outSubdir = if (variant == BuildVariant.RELEASE) "release" else "debug"
        val apkDir = File(rootDir, "app/build/outputs/apk/$outSubdir")
        val producedApk = apkDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) && it.length() > 0L }
            ?.maxByOrNull { it.lastModified() }

        if (producedApk == null) {
            val noApkMsg = "Gradle finished but no .apk file was generated in app/build/outputs/apk/$outSubdir."
            errors.add(noApkMsg)
            emit("[FAILED] $noApkMsg")
            return@withContext LocalCompileReport(
                passed = false,
                logs = logs,
                errors = errors,
                warnings = warnings,
                structuredErrors = structured,
                toolchainReport = toolchain,
                apkProducedPath = null,
                buildModeUsed = BuildMode.LOCAL,
                variant = variant
            )
        }

        val destDir = File(context.filesDir, "built_apks").apply { mkdirs() }
        val finalApk = File(destDir, "${project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${variant.label.lowercase()}_${System.currentTimeMillis()}.apk")
        producedApk.copyTo(finalApk, overwrite = true)
        emit("[SUCCESS] Real APK compiled & verified: ${finalApk.name} (${finalApk.length() / 1024} KB)")

        LocalCompileReport(
            passed = true,
            logs = logs,
            errors = errors,
            warnings = warnings,
            structuredErrors = structured,
            toolchainReport = toolchain,
            apkProducedPath = finalApk.absolutePath,
            buildModeUsed = BuildMode.LOCAL,
            variant = variant
        )
    }

    private fun checkAndroidProject(
        root: File,
        project: ImportedProject,
        logs: MutableList<String>,
        errors: MutableList<String>,
        warnings: MutableList<String>,
        structured: MutableList<StructuredBuildError>
    ) {
        val settingsFile = listOf("settings.gradle.kts", "settings.gradle")
            .map { File(root, it) }
            .firstOrNull { it.exists() }
        if (settingsFile == null) {
            val msg = "Missing settings.gradle or settings.gradle.kts in project root."
            errors.add(msg)
            structured.add(StructuredBuildError("settings.gradle.kts", 1, severity = "ERROR", message = msg))
            logs.add("[ERROR] settings.gradle(.kts) not found")
        } else {
            logs.add("[CHECK] Found ${settingsFile.name}")
            checkGradleSyntax(root, settingsFile, logs, errors, structured)
        }

        val appGradle = listOf("app/build.gradle.kts", "app/build.gradle")
            .map { File(root, it) }
            .firstOrNull { it.exists() }
        if (appGradle == null) {
            val msg = "Missing app/build.gradle or app/build.gradle.kts module configuration."
            errors.add(msg)
            structured.add(StructuredBuildError("app/build.gradle.kts", 1, severity = "ERROR", message = msg))
            logs.add("[ERROR] app/build.gradle(.kts) not found")
        } else {
            val rel = appGradle.relativeTo(root).path.replace('\\', '/')
            val gradleText = appGradle.readText()
            logs.add("[CHECK] Inspecting $rel")
            if (!gradleText.contains("compileSdk")) {
                val msg = "Missing compileSdk declaration."
                errors.add("$rel:1: $msg")
                structured.add(StructuredBuildError(rel, 1, severity = "ERROR", message = msg))
            }
            if (!gradleText.contains("applicationId") && !gradleText.contains("namespace")) {
                val msg = "Missing applicationId or namespace."
                errors.add("$rel:1: $msg")
                structured.add(StructuredBuildError(rel, 1, severity = "ERROR", message = msg))
            }
            if (!gradleText.contains("minSdk")) {
                warnings.add("$rel: minSdk not explicitly specified.")
            }
            checkGradleSyntax(root, appGradle, logs, errors, structured)
        }

        // Validate AndroidManifest.xml and XML resource files with exact line numbers
        val xmlFiles = project.files.filter { !it.isDirectory && it.relativePath.endsWith(".xml", true) }
        val manifestNode = xmlFiles.firstOrNull { it.name.equals("AndroidManifest.xml", true) }
        if (manifestNode == null) {
            val msg = "Missing AndroidManifest.xml."
            errors.add(msg)
            structured.add(StructuredBuildError("app/src/main/AndroidManifest.xml", 1, severity = "ERROR", message = msg))
            logs.add("[ERROR] AndroidManifest.xml not found")
        }

        for (xmlNode in xmlFiles.take(40)) {
            val xmlFile = File(root, xmlNode.relativePath)
            if (!xmlFile.exists()) continue
            try {
                val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile)
                if (xmlNode.name.equals("AndroidManifest.xml", true)) {
                    val rootTag = doc.documentElement?.tagName
                    if (rootTag != "manifest") {
                        val msg = "Root element must be <manifest>, found <$rootTag>."
                        errors.add("${xmlNode.relativePath}:1: $msg")
                        structured.add(StructuredBuildError(xmlNode.relativePath, 1, severity = "ERROR", message = msg))
                    }
                    val content = xmlFile.readText()
                    if (!content.contains("android.intent.action.MAIN") || !content.contains("android.intent.category.LAUNCHER")) {
                        warnings.add("${xmlNode.relativePath}: No MAIN/LAUNCHER activity intent-filter found.")
                    }
                    logs.add("[CHECK] Validated ${xmlNode.relativePath} XML structure")
                }
            } catch (spe: SAXParseException) {
                val line = spe.lineNumber.takeIf { it > 0 } ?: 1
                val col = spe.columnNumber.takeIf { it > 0 }
                val msg = spe.message ?: "Malformed XML"
                errors.add("${xmlNode.relativePath}:$line: $msg")
                structured.add(StructuredBuildError(xmlNode.relativePath, line, col, "ERROR", msg))
                logs.add("[ERROR] ${xmlNode.relativePath}:$line: XML parse failure: $msg")
            } catch (err: Exception) {
                val msg = err.message ?: "XML parse failure"
                errors.add("${xmlNode.relativePath}:1: $msg")
                structured.add(StructuredBuildError(xmlNode.relativePath, 1, severity = "ERROR", message = msg))
                logs.add("[ERROR] ${xmlNode.relativePath}: $msg")
            }
        }

        checkKotlinJavaSyntax(root, project, logs, errors, structured)
    }

    private fun checkGradleSyntax(
        root: File,
        gradleFile: File,
        logs: MutableList<String>,
        errors: MutableList<String>,
        structured: MutableList<StructuredBuildError>
    ) {
        val rel = gradleFile.relativeTo(root).path.replace('\\', '/')
        val issue = findDelimiterError(gradleFile.readText())
        if (issue != null) {
            errors.add("$rel:${issue.line}: ${issue.message}")
            structured.add(StructuredBuildError(rel, issue.line, severity = "ERROR", message = issue.message))
            logs.add("[ERROR] $rel:${issue.line}: ${issue.message}")
        }
    }

    private fun checkFlutterProject(
        root: File,
        logs: MutableList<String>,
        errors: MutableList<String>,
        warnings: MutableList<String>,
        structured: MutableList<StructuredBuildError>
    ) {
        val pubspec = File(root, "pubspec.yaml")
        if (!pubspec.exists()) {
            val msg = "Missing pubspec.yaml in Flutter project root."
            errors.add(msg)
            structured.add(StructuredBuildError("pubspec.yaml", 1, severity = "ERROR", message = msg))
        } else {
            val txt = pubspec.readText()
            if (!txt.contains("name:")) {
                errors.add("pubspec.yaml:1: Missing 'name:' entry.")
                structured.add(StructuredBuildError("pubspec.yaml", 1, severity = "ERROR", message = "Missing 'name:' entry."))
            }
            if (!txt.contains("flutter:")) warnings.add("pubspec.yaml: Missing 'flutter:' section.")
            logs.add("[CHECK] Validated pubspec.yaml")
        }
        val mainDart = File(root, "lib/main.dart")
        if (!mainDart.exists()) {
            val msg = "Missing lib/main.dart entry point."
            errors.add(msg)
            structured.add(StructuredBuildError("lib/main.dart", 1, severity = "ERROR", message = msg))
        } else {
            logs.add("[CHECK] Found lib/main.dart")
        }
    }

    private fun checkWebProject(
        root: File,
        project: ImportedProject,
        logs: MutableList<String>,
        errors: MutableList<String>,
        warnings: MutableList<String>,
        structured: MutableList<StructuredBuildError>
    ) {
        val entry = project.entryHtmlRelativePath
        if (entry == null) {
            val msg = "No entry .html file found."
            errors.add(msg)
            structured.add(StructuredBuildError("index.html", 1, severity = "ERROR", message = msg))
            return
        }
        val html = File(root, entry).readText()
        if (!html.contains("<html", true) && !html.contains("<body", true)) {
            warnings.add("$entry: Missing <html> or <body> tags (browser will use quirks mode).")
        }
        val openScripts = Regex("<script\\b", RegexOption.IGNORE_CASE).findAll(html).count()
        val closeScripts = Regex("</script>", RegexOption.IGNORE_CASE).findAll(html).count()
        if (openScripts != closeScripts) {
            val msg = "Mismatched <script> ($openScripts) and </script> ($closeScripts) tags."
            errors.add("$entry:1: $msg")
            structured.add(StructuredBuildError(entry, 1, severity = "ERROR", message = msg))
        }
        logs.add("[CHECK] Validated web entry $entry (ready to wrap into Android WebView APK)")
    }

    private fun checkKotlinJavaSyntax(
        root: File,
        project: ImportedProject,
        logs: MutableList<String>,
        errors: MutableList<String>,
        structured: MutableList<StructuredBuildError>
    ) {
        val sourceFiles = project.files.filter {
            !it.isDirectory && (it.relativePath.endsWith(".kt", true) || it.relativePath.endsWith(".java", true))
        }
        var checked = 0
        for (node in sourceFiles.take(100)) {
            val file = File(root, node.relativePath)
            if (!file.exists()) continue
            checked++
            val code = file.readText()
            val issue = findDelimiterError(code)
            if (issue != null) {
                errors.add("${node.relativePath}:${issue.line}: ${issue.message}")
                structured.add(StructuredBuildError(node.relativePath, issue.line, severity = "ERROR", message = issue.message))
                logs.add("[ERROR] ${node.relativePath}:${issue.line}: ${issue.message}")
            }
        }
        if (checked > 0) {
            logs.add("[CHECK] Scanned $checked Kotlin/Java source file(s)")
        }
    }

    private data class LineIssue(val line: Int, val message: String)

    private fun findDelimiterError(code: String): LineIssue? {
        var line = 1
        var inLineComment = false
        var inBlockComment = false
        var blockCommentStartLine = 1
        var inString = false
        var stringStartLine = 1
        var inChar = false
        var escaped = false

        val braceStack = ArrayDeque<Int>()
        val parenStack = ArrayDeque<Int>()

        var i = 0
        while (i < code.length) {
            val ch = code[i]
            val next = if (i + 1 < code.length) code[i + 1] else '\u0000'

            if (ch == '\n') {
                line++
                inLineComment = false
                inChar = false
                escaped = false
                i++
                continue
            }

            if (inLineComment) {
                i++
                continue
            }

            if (inBlockComment) {
                if (ch == '*' && next == '/') {
                    inBlockComment = false
                    i += 2
                    continue
                }
                i++
                continue
            }

            if (escaped) {
                escaped = false
                i++
                continue
            }

            if (inString) {
                if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                i++
                continue
            }

            if (inChar) {
                if (ch == '\\') {
                    escaped = true
                } else if (ch == '\'') {
                    inChar = false
                }
                i++
                continue
            }

            if (ch == '/' && next == '/') {
                inLineComment = true
                i += 2
                continue
            }
            if (ch == '/' && next == '*') {
                inBlockComment = true
                blockCommentStartLine = line
                i += 2
                continue
            }
            if (ch == '"') {
                // Skip Kotlin triple-quoted raw strings cleanly
                if (next == '"' && i + 2 < code.length && code[i + 2] == '"') {
                    val closeIdx = code.indexOf("\"\"\"", i + 3)
                    if (closeIdx < 0) {
                        return LineIssue(line, "Unterminated multi-line string literal '\"\"\"'.")
                    }
                    line += code.substring(i + 3, closeIdx + 3).count { it == '\n' }
                    i = closeIdx + 3
                    continue
                }
                inString = true
                stringStartLine = line
                i++
                continue
            }
            if (ch == '\'') {
                inChar = true
                i++
                continue
            }

            when (ch) {
                '{' -> braceStack.addLast(line)
                '}' -> {
                    if (braceStack.isEmpty()) {
                        return LineIssue(line, "Unexpected closing brace '}' with no matching '{'.")
                    }
                    braceStack.removeLast()
                }
                '(' -> parenStack.addLast(line)
                ')' -> {
                    if (parenStack.isEmpty()) {
                        return LineIssue(line, "Unexpected closing parenthesis ')' with no matching '('.")
                    }
                    parenStack.removeLast()
                }
            }
            i++
        }

        if (inBlockComment) return LineIssue(blockCommentStartLine, "Unclosed block comment '/*' started at line $blockCommentStartLine.")
        if (inString) return LineIssue(stringStartLine, "Unterminated string literal started at line $stringStartLine.")
        if (braceStack.isNotEmpty()) {
            val openLine = braceStack.last()
            return LineIssue(openLine, "Unbalanced curly braces '{' / '}' — unclosed '{' at line $openLine.")
        }
        if (parenStack.isNotEmpty()) {
            val openLine = parenStack.last()
            return LineIssue(openLine, "Unbalanced parentheses '(' / ')' — unclosed '(' at line $openLine.")
        }
        return null
    }
}
