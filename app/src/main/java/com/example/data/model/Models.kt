package com.example.data.model

import android.graphics.Bitmap

enum class ApiProvider(val displayName: String, val docsUrl: String) {
    GITHUB("GitHub", "https://github.com/settings/tokens"),
    GEMINI("Gemini", "https://aistudio.google.com/apikey"),
    GROQ("Groq", "https://console.groq.com/keys")
}

enum class AiEngine(val label: String) {
    GEMINI("Gemini"),
    GROQ("Groq (free)")
}

enum class AppThemeStyle(val title: String, val description: String) {
    DEEP_NAVY("Deep Slate Navy", "Signature DroidForge dark slate UI"),
    AMOLED_DARK("Midnight OLED", "True pitch-black high contrast surface"),
    CYBER_BLUE("Cyber Steel", "Cool steel-blue developer studio tone")
}

enum class BuildMode(val label: String, val description: String) {
    LOCAL("Local Engine", "On-device Gradle/SDK toolchain & static compiler"),
    CLOUD("Cloud Build (GitHub Actions)", "Compile real APK on your GitHub repository")
}

enum class BuildVariant(val label: String, val gradleTask: String) {
    DEBUG("Debug", "assembleDebug"),
    RELEASE("Release", "assembleRelease")
}

enum class NewProjectTemplate(val title: String, val language: String, val subtitle: String) {
    KOTLIN_COMPOSE("Kotlin + Jetpack Compose", "Kotlin", "Modern Material 3 declarative UI"),
    KOTLIN_VIEWS("Kotlin + XML Views", "Kotlin", "Classic AppCompat Activity & XML layout"),
    JAVA_VIEWS("Java + XML Views", "Java", "Standard Java Android project with XML"),
    WEBVIEW_APP("Android WebView App", "Kotlin + HTML", "Offline HTML/CSS/JS wrapped in Android APK")
}

data class NewProjectConfig(
    val appName: String,
    val packageName: String,
    val template: NewProjectTemplate,
    val minSdk: Int = 24,
    val targetSdk: Int = 35,
    val versionName: String = "1.0.0",
    val versionCode: Int = 1
)

data class SdkConfig(
    val sdkPath: String = "",
    val jdkPath: String = "",
    val gradleHome: String = "",
    val buildToolsVersion: String = "35.0.0",
    val compileSdk: Int = 35,
    val minSdk: Int = 24
)

data class GradleConfig(
    val gradleVersion: String = "8.10.2",
    val maxHeapMb: Int = 1536,
    val autoTuneResources: Boolean = true,
    val offlineMode: Boolean = false,
    val parallelBuild: Boolean = true,
    val daemonEnabled: Boolean = false
)

data class SigningConfig(
    val useCustomReleaseKeystore: Boolean = false,
    val keystorePath: String = "",
    val keyAlias: String = "release",
    val hasSavedPasswords: Boolean = false
)

data class DeviceResourcesSnapshot(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val lowMemory: Boolean,
    val availableStorageMb: Long,
    val totalStorageMb: Long,
    val cpuCores: Int,
    val supportedAbis: List<String>,
    val recommendedHeapMb: Int,
    val recommendedWorkers: Int
)

data class ToolchainComponentStatus(
    val name: String,
    val executableOrPath: String,
    val isAvailable: Boolean,
    val versionOrNote: String,
    val isRequired: Boolean = true
)

data class ToolchainAuditReport(
    val components: List<ToolchainComponentStatus>,
    val isReadyForLocalApkBuild: Boolean,
    val missingRequired: List<String>,
    val summaryMessage: String
)

data class StructuredBuildError(
    val filePath: String,
    val lineNumber: Int? = null,
    val columnNumber: Int? = null,
    val severity: String = "ERROR",
    val message: String,
    val rawLine: String = message
)

data class BuildHistoryRecord(
    val id: Long = 0L,
    val projectId: String,
    val projectName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val buildMode: BuildMode,
    val buildVariant: BuildVariant,
    val status: String, // "SUCCESS" or "FAILED"
    val apkFilePath: String? = null,
    val apkFileName: String? = null,
    val apkSizeBytes: Long = 0L,
    val errorSummary: String? = null,
    val primaryErrorFile: String? = null,
    val primaryErrorLine: Int? = null,
    val logText: String = "",
    val durationMs: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiCodeReviewResult(
    val engine: AiEngine,
    val modelUsed: String,
    val filePath: String,
    val summary: String,
    val issues: List<String>,
    val explanation: String,
    val correctedCode: String?
)

sealed interface ConnectionStatus {
    data object NotConfigured : ConnectionStatus
    data object SavedUnverified : ConnectionStatus
    data object Checking : ConnectionStatus
    data class Connected(val summary: String, val scopesOrModel: String? = null) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}

data class ProviderUiState(
    val inputKey: String = "",
    val hasSavedKey: Boolean = false,
    val status: ConnectionStatus = ConnectionStatus.NotConfigured,
    val isBusy: Boolean = false
)

enum class ProjectType(val badge: String) {
    ANDROID_GRADLE("Android Gradle"),
    FLUTTER("Flutter"),
    WEB_HTML("Web / HTML"),
    WEBSITE_WRAPPER("Website APK"),
    GENERIC_CODE("Source Bundle")
}

data class ProjectFileNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val language: String
)

data class ImportedProject(
    val id: String,
    val name: String,
    val rootDirPath: String,
    val type: ProjectType,
    val detectedLanguages: List<String>,
    val files: List<ProjectFileNode>,
    val entryHtmlRelativePath: String? = null,
    val totalSizeBytes: Long = 0L,
    val importedAtMillis: Long = System.currentTimeMillis()
)

data class ApkAnalysisResult(
    val fileName: String,
    val localApkPath: String,
    val fileSizeBytes: Long,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int?,
    val targetSdk: Int?,
    val permissions: List<String>,
    val activities: List<String>,
    val services: List<String>,
    val receivers: List<String>,
    val dexCount: Int,
    val nativeAbis: List<String>,
    val signatureEntries: List<String>,
    val totalEntries: Int,
    val webAssetPaths: List<String>,
    val allEntries: List<ApkEntryInfo>,
    val iconBitmap: Bitmap? = null
)

data class ApkEntryInfo(
    val path: String,
    val compressedSize: Long,
    val uncompressedSize: Long
)

data class ConsoleLogEntry(
    val id: Long,
    val level: String,
    val message: String,
    val source: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class GitHubRepoSummary(
    val id: Long,
    val name: String,
    val fullName: String,
    val owner: String,
    val isPrivate: Boolean,
    val defaultBranch: String,
    val htmlUrl: String
)

data class GitHubWorkflowRun(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val htmlUrl: String,
    val createdAt: String
)

data class GitHubArtifact(
    val id: Long,
    val name: String,
    val sizeInBytes: Long,
    val downloadUrl: String
)

data class GitHubJobStep(
    val number: Int,
    val name: String,
    val status: String,
    val conclusion: String?
)

data class GitHubJobDetail(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val steps: List<GitHubJobStep>
)

data class LocalCompileReport(
    val passed: Boolean,
    val logs: List<String>,
    val errors: List<String>,
    val warnings: List<String>,
    val structuredErrors: List<StructuredBuildError> = emptyList(),
    val toolchainReport: ToolchainAuditReport? = null,
    val apkProducedPath: String? = null,
    val buildModeUsed: BuildMode = BuildMode.LOCAL,
    val variant: BuildVariant = BuildVariant.DEBUG
)

data class AiErrorAnalysis(
    val engine: AiEngine,
    val modelUsed: String,
    val errorSummary: String,
    val simpleExplanation: String,
    val suggestedTargetFile: String?,
    val suggestedLineNumber: Int? = null,
    val correctedCode: String?,
    val stepByStepFix: String,
    val isApplied: Boolean = false,
    val isVerified: Boolean = false,
    val verificationNote: String? = null
)

data class WebsiteApkConfig(
    val url: String,
    val appName: String,
    val packageName: String,
    val enableJavaScript: Boolean = true,
    val enableDomStorage: Boolean = true,
    val pullToRefresh: Boolean = true,
    val offlineFallback: Boolean = true
)
