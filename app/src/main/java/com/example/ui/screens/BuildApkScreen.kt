package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.AiEngine
import com.example.data.model.AiErrorAnalysis
import com.example.data.model.BuildMode
import com.example.data.model.BuildVariant
import com.example.data.model.ConnectionStatus
import com.example.data.model.DeviceResourcesSnapshot
import com.example.data.model.GitHubArtifact
import com.example.data.model.GitHubJobDetail
import com.example.data.model.GitHubRepoSummary
import com.example.data.model.GitHubWorkflowRun
import com.example.data.model.GradleConfig
import com.example.data.model.ImportedProject
import com.example.data.model.LocalCompileReport
import com.example.data.model.ProviderUiState
import com.example.data.model.SdkConfig
import com.example.data.model.SigningConfig
import com.example.data.model.StructuredBuildError
import com.example.data.model.ToolchainAuditReport
import com.example.data.remote.RepoContentEntry
import com.example.ui.components.GeminiBrandIcon
import com.example.ui.components.GroqBrandIcon
import com.example.ui.theme.CyanBlueGradient
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeAmberBadgeBg
import com.example.ui.theme.ForgeBlueBadgeBg
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeEmeraldButton
import com.example.ui.theme.ForgeEmeraldFill
import com.example.ui.theme.ForgeError
import com.example.ui.theme.ForgeErrorBg
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.ForgeTealBadgeBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalForgeColors
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildApkScreen(
    activeProject: ImportedProject?,
    buildMode: BuildMode,
    buildVariant: BuildVariant,
    deviceResources: DeviceResourcesSnapshot,
    toolchainReport: ToolchainAuditReport?,
    sdkConfig: SdkConfig,
    gradleConfig: GradleConfig,
    signingConfig: SigningConfig,
    githubState: ProviderUiState,
    geminiState: ProviderUiState,
    groqState: ProviderUiState,
    selectedEngine: AiEngine,
    repos: List<GitHubRepoSummary>,
    selectedRepo: GitHubRepoSummary?,
    repoEntries: List<RepoContentEntry>,
    repoCurrentPath: String,
    workflowRuns: List<GitHubWorkflowRun>,
    runArtifacts: List<GitHubArtifact>,
    uploadProgress: String?,
    localCompileReport: LocalCompileReport?,
    structuredBuildErrors: List<StructuredBuildError>,
    buildStageLogs: List<String>,
    activeBuildJobs: List<GitHubJobDetail>,
    isBuildPolling: Boolean,
    isLocalBuilding: Boolean,
    compiledApkFile: File?,
    buildErrorInput: String,
    aiAnalysis: AiErrorAnalysis?,
    isAiAnalyzing: Boolean,
    onSelectBuildMode: (BuildMode) -> Unit,
    onSelectBuildVariant: (BuildVariant) -> Unit,
    onRefreshToolchain: () -> Unit,
    onRunLocalCheck: () -> Unit,
    onRunFullLocalBuild: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBuildHistory: () -> Unit,
    onOpenFileInEditor: (String, Int?) -> Unit,
    onSelectEngine: (AiEngine) -> Unit,
    onRefreshRepos: () -> Unit,
    onSelectRepo: (GitHubRepoSummary) -> Unit,
    onBrowsePath: (String) -> Unit,
    onCreateRepoAndUpload: (String, Boolean) -> Unit,
    onUploadActiveProject: (ImportedProject, Boolean) -> Unit,
    onTriggerBuild: () -> Unit,
    onRefreshRuns: () -> Unit,
    onDownloadArtifact: (GitHubArtifact) -> Unit,
    onExportCompiledApk: () -> Unit,
    onRenameCompiledApk: (String) -> Unit,
    onInspectCompiledApk: () -> Unit,
    onLoadFailedRunLogs: (Long) -> Unit,
    onBuildErrorInputChange: (String) -> Unit,
    onAnalyzeBuildError: (String) -> Unit,
    onApplyAndVerifyAiFix: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val forge = LocalForgeColors.current
    val context = LocalContext.current
    var showCreateRepoDialog by remember { mutableStateOf(false) }
    var showRenameApkDialog by remember { mutableStateOf(false) }
    var newRepoName by remember(activeProject?.name) {
        mutableStateOf(
            activeProject?.name?.lowercase()?.replace(Regex("[^a-z0-9-]"), "-")?.trim('-')?.ifBlank { "droidforge-app" }
                ?: "droidforge-app"
        )
    }
    var newRepoPrivate by remember { mutableStateOf(false) }

    val githubConnected = githubState.status is ConnectionStatus.Connected
    val validApkReady = compiledApkFile != null && compiledApkFile.exists() && compiledApkFile.length() > 0L

    Scaffold(
        containerColor = forge.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(forge.background)
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 44.dp, bottom = 44.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("build_apk_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = forge.textPrimary)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("APK Compiler", style = MaterialTheme.typography.titleLarge, color = forge.textPrimary)
                            Text(
                                "Independent Local Engine • Optional GitHub Cloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = forge.textSecondary
                            )
                        }
                        IconButton(
                            onClick = onOpenBuildHistory,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("build_open_history_button")
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = "Build History", tint = ForgeEmeraldAccent)
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("build_header_settings_button")
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ForgeCyan)
                        }
                    }
                }

                // Target Project + Build Mode & Variant + Hardware Resource Card
                item {
                    ForgeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Project & Configuration", style = MaterialTheme.typography.labelLarge, color = ForgeCyan)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (signingConfig.useCustomReleaseKeystore && buildVariant == BuildVariant.RELEASE) {
                                    ForgeTealBadgeBg
                                } else {
                                    ForgeBlueBadgeBg
                                }
                            ) {
                                Text(
                                    text = if (buildVariant == BuildVariant.RELEASE && signingConfig.useCustomReleaseKeystore) {
                                        "Custom Keystore"
                                    } else {
                                        "Debug Keystore"
                                    },
                                    color = if (buildVariant == BuildVariant.RELEASE && signingConfig.useCustomReleaseKeystore) {
                                        ForgeEmeraldAccent
                                    } else {
                                        ForgeCyan
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        if (activeProject != null) {
                            Text(activeProject.name, style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                            Text(
                                text = "${activeProject.type.badge} • ${activeProject.files.count { !it.isDirectory }} files • compileSdk ${sdkConfig.compileSdk}",
                                color = forge.textSecondary,
                                fontSize = 13.sp
                            )
                        } else {
                            Text(
                                text = "No local project selected. Create or import a project from the Dashboard, or build directly from a GitHub repo in Cloud mode.",
                                color = forge.textSecondary,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Build Mode Switcher: Independent Local vs Cloud
                        Text("Compilation Engine", color = forge.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BuildModeTile(
                                selected = buildMode == BuildMode.LOCAL,
                                title = "Local Engine",
                                subtitle = "On-device Gradle/SDK",
                                icon = Icons.Outlined.PhoneAndroid,
                                testTag = "build_mode_local_button",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectBuildMode(BuildMode.LOCAL) }
                            )
                            BuildModeTile(
                                selected = buildMode == BuildMode.CLOUD,
                                title = "Cloud Build",
                                subtitle = "GitHub Actions",
                                icon = Icons.Outlined.Cloud,
                                testTag = "build_mode_cloud_button",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectBuildMode(BuildMode.CLOUD) }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Build Variant Switcher: Debug vs Release
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Build Type", color = forge.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BuildVariant.entries.forEach { variant ->
                                    val selected = buildVariant == variant
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectBuildVariant(variant) },
                                        label = { Text(variant.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (variant == BuildVariant.RELEASE) ForgeAmberBadgeBg else ForgeTealBadgeBg,
                                            selectedLabelColor = if (variant == BuildVariant.RELEASE) ForgeAmber else ForgeEmeraldAccent,
                                            containerColor = forge.cardElevated,
                                            labelColor = forge.textSecondary
                                        ),
                                        modifier = Modifier.testTag("build_variant_${variant.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Hardware Resource Manager Strip
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = forge.cardElevated,
                            border = BorderStroke(1.dp, forge.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Memory, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "RAM ${deviceResources.availableRamMb}/${deviceResources.totalRamMb} MB • ${deviceResources.cpuCores} CPU • ${deviceResources.availableStorageMb} MB free",
                                        color = forge.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val effectiveHeap = if (gradleConfig.autoTuneResources) deviceResources.recommendedHeapMb else gradleConfig.maxHeapMb
                                    val effectiveWorkers = if (gradleConfig.autoTuneResources) deviceResources.recommendedWorkers else 2
                                    Text(
                                        text = "Auto-tuned JVM Heap: -Xmx${effectiveHeap}m • Workers: $effectiveWorkers • Gradle ${gradleConfig.gradleVersion}",
                                        color = forge.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // SECTION 1: LOCAL INDEPENDENT ENGINE
                if (buildMode == BuildMode.LOCAL) {
                    item {
                        ForgeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Local Compilation Engine", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                    Text(
                                        "Real on-device Gradle, JDK, AAPT2 & D8 build pipeline",
                                        color = forge.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshToolchain,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("refresh_toolchain_button")
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = "Re-scan Toolchain", tint = ForgeCyan)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (toolchainReport != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (toolchainReport.isReadyForLocalApkBuild) ForgeTealBadgeBg else ForgeAmberBadgeBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (toolchainReport.isReadyForLocalApkBuild) ForgeEmeraldAccent.copy(alpha = 0.4f) else ForgeAmber.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (toolchainReport.isReadyForLocalApkBuild) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                                contentDescription = null,
                                                tint = if (toolchainReport.isReadyForLocalApkBuild) ForgeEmeraldAccent else ForgeAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = toolchainReport.summaryMessage,
                                                color = if (toolchainReport.isReadyForLocalApkBuild) ForgeEmeraldAccent else ForgeAmber,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        toolchainReport.components.forEach { comp ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (comp.isAvailable) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = if (comp.isAvailable) ForgeEmeraldAccent else if (comp.isRequired) ForgeError else forge.textMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = comp.name,
                                                    color = forge.textPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.width(120.dp)
                                                )
                                                Text(
                                                    text = comp.versionOrNote,
                                                    color = forge.textSecondary,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        if (!toolchainReport.isReadyForLocalApkBuild) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "DroidForge embeds APK cryptographic verification (apksig) & syntax/XML checks, while full JDK 17 + Android SDK + AAPT2 + AndroidX libraries (~2 GB native binaries) require an external local SDK path or Cloud Build due to Android OS sandbox & APK size limits.",
                                                color = forge.textSecondary,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = onOpenSettings,
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, ForgeAmber)
                                                ) {
                                                    Text("Configure SDK Paths", color = ForgeAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                                OutlinedButton(
                                                    onClick = { onSelectBuildMode(BuildMode.CLOUD) },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, ForgeCyan)
                                                ) {
                                                    Text("Use Cloud Build", color = ForgeCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onRunLocalCheck,
                                    enabled = activeProject != null && !isLocalBuilding,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("run_local_compile_check_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ForgeInputBorder)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Static Check", color = forge.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (activeProject != null && !isLocalBuilding) CyanBlueGradient else CyanBlueGradient)
                                        .clickable(enabled = activeProject != null && !isLocalBuilding) {
                                            onRunFullLocalBuild()
                                        }
                                        .testTag("run_local_apk_build_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLocalBuilding) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF06131E))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Building...", color = Color(0xFF06131E), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Build, contentDescription = null, tint = Color(0xFF06131E), modifier = Modifier.size(17.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Build ${buildVariant.label} APK", color = Color(0xFF06131E), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 2: CLOUD BUILD (GITHUB ACTIONS)
                if (buildMode == BuildMode.CLOUD) {
                    item {
                        ForgeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("GitHub Actions Cloud Build", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                    Text("Build ${buildVariant.label} APK on your GitHub account", color = forge.textSecondary, fontSize = 12.sp)
                                }
                                if (githubConnected) {
                                    IconButton(onClick = onRefreshRepos, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Repos", tint = ForgeCyan)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ForgeBlueBadgeBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Optional cloud builder using your own GitHub token ('repo' + 'workflow'). Tokens are redacted from all build logs.",
                                        color = forge.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (!githubConnected) {
                                Text(
                                    text = "GitHub is not connected yet. Connect your Personal Access Token in Settings, or switch back to Local Engine.",
                                    color = ForgeAmber,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onOpenSettings,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("build_open_settings_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = Color(0xFF06131E))
                                    ) {
                                        Text("Configure GitHub", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onSelectBuildMode(BuildMode.LOCAL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, ForgeInputBorder)
                                    ) {
                                        Text("Use Local Engine", color = forge.textPrimary, fontSize = 13.sp)
                                    }
                                }
                            } else {
                                if (uploadProgress != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ForgeCyan)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(uploadProgress, color = ForgeCyan, fontSize = 13.sp)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                if (activeProject != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { showCreateRepoDialog = true },
                                            enabled = uploadProgress == null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("cloud_new_repo_build_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = ForgeEmeraldButton, contentColor = forge.textPrimary)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("New Repo & Build", fontSize = 12.5.sp, maxLines = 1)
                                        }

                                        if (selectedRepo != null) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(CyanBlueGradient)
                                                    .clickable(enabled = uploadProgress == null && !isBuildPolling) {
                                                        onUploadActiveProject(activeProject, false)
                                                    }
                                                    .testTag("cloud_compile_build_button"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = Color(0xFF06131E), modifier = Modifier.size(17.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Push & Build", color = Color(0xFF06131E), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Text("Your Repositories (${repos.size})", style = MaterialTheme.typography.labelLarge, color = forge.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))

                                if (repos.isEmpty()) {
                                    Text("No repositories loaded yet. Tap refresh above.", color = forge.textSecondary, fontSize = 12.5.sp)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        repos.take(6).forEach { repo ->
                                            val isSel = selectedRepo?.id == repo.id
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onSelectRepo(repo) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSel) ForgeTealBadgeBg else forge.cardElevated,
                                                border = BorderStroke(1.dp, if (isSel) ForgeEmeraldAccent.copy(alpha = 0.5f) else forge.cardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(repo.fullName, color = forge.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                                        Text(
                                                            text = "${if (repo.isPrivate) "Private" else "Public"} • branch: ${repo.defaultBranch}",
                                                            color = forge.textMuted,
                                                            fontSize = 11.5.sp
                                                        )
                                                    }
                                                    if (isSel) {
                                                        Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = ForgeEmeraldAccent, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Selected Repository Contents & Actions Workflow Runs
                    if (selectedRepo != null && githubConnected) {
                        item {
                            ForgeCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Workflow Runs • ${selectedRepo.name}", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                        Text("GitHub Actions APK Compilation", color = forge.textSecondary, fontSize = 12.5.sp)
                                    }
                                    Row {
                                        IconButton(onClick = onRefreshRuns, modifier = Modifier.size(44.dp)) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Runs", tint = ForgeCyan)
                                        }
                                        IconButton(onClick = onTriggerBuild, modifier = Modifier.size(44.dp)) {
                                            Icon(Icons.Outlined.Build, contentDescription = "Trigger Build", tint = ForgeEmeraldAccent)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (workflowRuns.isEmpty()) {
                                    Text("No workflow runs found for this repo yet.", color = forge.textSecondary, fontSize = 13.sp)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        workflowRuns.take(5).forEach { run ->
                                            val isFailure = run.conclusion == "failure"
                                            val isSuccess = run.conclusion == "success"
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = forge.cardElevated,
                                                border = BorderStroke(1.dp, forge.cardBorder)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(run.name, color = forge.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                                        Text(
                                                            text = (run.conclusion ?: run.status).uppercase(),
                                                            color = when {
                                                                isSuccess -> ForgeEmeraldAccent
                                                                isFailure -> ForgeError
                                                                else -> ForgeAmber
                                                            },
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                runCatching {
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(run.htmlUrl)))
                                                                }
                                                            },
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                            border = BorderStroke(1.dp, ForgeInputBorder)
                                                        ) {
                                                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(14.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("View Run", color = ForgeCyan, fontSize = 12.sp)
                                                        }
                                                        if (isFailure) {
                                                            Button(
                                                                onClick = { onLoadFailedRunLogs(run.id) },
                                                                colors = ButtonDefaults.buttonColors(containerColor = ForgeErrorBg, contentColor = ForgeError),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text("Analyze Failure", fontSize = 12.sp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (runArtifacts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Compiled APK Artifacts", color = ForgeEmeraldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    runArtifacts.forEach { art ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(art.name, color = forge.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                Text(formatBytes(art.sizeInBytes), color = forge.textMuted, fontSize = 11.5.sp)
                                            }
                                            Button(
                                                onClick = { onDownloadArtifact(art) },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ForgeEmeraldButton, contentColor = forge.textPrimary),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Outlined.Download, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Download APK", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                if (repoEntries.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Repo Files: /$repoCurrentPath",
                                            color = forge.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (repoCurrentPath.isNotEmpty()) {
                                            TextButton(onClick = {
                                                val parent = repoCurrentPath.substringBeforeLast('/', "")
                                                onBrowsePath(parent)
                                            }) {
                                                Text("Up", color = ForgeCyan)
                                            }
                                        }
                                    }
                                    repoEntries.take(10).forEach { entry ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = entry.type == "dir") { onBrowsePath(entry.path) }
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (entry.type == "dir") Icons.Outlined.Folder else Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = if (entry.type == "dir") ForgeCyan else forge.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(entry.name, color = forge.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // LIVE COMPILE & BUILD CONSOLE + REAL APK OUTPUT CARD
                if (buildStageLogs.isNotEmpty() || activeBuildJobs.isNotEmpty() || isBuildPolling || isLocalBuilding || validApkReady) {
                    item {
                        ForgeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Terminal, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Build Console Output", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                }
                                if (isBuildPolling || isLocalBuilding) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ForgeCyan)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Compiling...", color = ForgeCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            if (buildStageLogs.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = forge.background,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, forge.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        buildStageLogs.takeLast(20).forEach { line ->
                                            val lineColor = when {
                                                line.startsWith("[ERROR]") || line.startsWith("[FAILED]") -> ForgeError
                                                line.startsWith("[OK]") || line.startsWith("[SUCCESS]") -> ForgeEmeraldAccent
                                                line.startsWith("[WARN]") -> ForgeAmber
                                                line.startsWith("[HW]") || line.startsWith("[TOOLCHAIN]") -> ForgeCyan
                                                else -> forge.textSecondary
                                            }
                                            Text(
                                                text = line,
                                                color = lineColor,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }
                            }

                            if (localCompileReport != null && !localCompileReport.passed && activeProject != null && selectedRepo != null && buildMode == BuildMode.CLOUD) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { onUploadActiveProject(activeProject, true) },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, ForgeAmber),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Build on Cloud Anyway", color = ForgeAmber, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }

                            if (activeBuildJobs.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                activeBuildJobs.forEach { job ->
                                    Text(
                                        text = "${job.name} (${job.conclusion ?: job.status})",
                                        color = forge.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    job.steps.forEach { step ->
                                        val isOk = step.conclusion == "success"
                                        val isFail = step.conclusion == "failure"
                                        val isRunning = step.status == "in_progress"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            when {
                                                isRunning -> CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ForgeCyan)
                                                isOk -> Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(15.dp))
                                                isFail -> Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = ForgeError, modifier = Modifier.size(15.dp))
                                                else -> Icon(Icons.Outlined.Build, contentDescription = null, tint = forge.textMuted, modifier = Modifier.size(14.dp))
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = step.name,
                                                color = when {
                                                    isFail -> ForgeError
                                                    isOk -> forge.textPrimary
                                                    isRunning -> ForgeCyan
                                                    else -> forge.textMuted
                                                },
                                                fontSize = 12.5.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // Compiled APK card ONLY when an actual APK exists on disk
                            if (validApkReady && compiledApkFile != null) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ForgeTealBadgeBg,
                                    border = BorderStroke(1.dp, ForgeEmeraldAccent.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Android, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(22.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Compiled APK Ready!", color = ForgeEmeraldAccent, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                                Text("${compiledApkFile.name} • ${formatBytes(compiledApkFile.length())}", color = forge.textSecondary, fontSize = 12.sp)
                                            }
                                            IconButton(
                                                onClick = { showRenameApkDialog = true },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("rename_compiled_apk_button")
                                            ) {
                                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename APK", tint = ForgeCyan, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onExportCompiledApk,
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .testTag("download_compiled_apk_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = Color(0xFF06131E)),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Save APK", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                            }

                                            Button(
                                                onClick = {
                                                    runCatching {
                                                        val uri = FileProvider.getUriForFile(
                                                            context,
                                                            "${context.packageName}.fileprovider",
                                                            compiledApkFile
                                                        )
                                                        val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                                            setDataAndType(uri, "application/vnd.android.package-archive")
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                        context.startActivity(installIntent)
                                                    }.onFailure {
                                                        onShowMessage("Use 'Save APK' to export to Downloads, then tap it in Files to install.")
                                                    }
                                                },
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .testTag("install_compiled_apk_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ForgeEmeraldButton, contentColor = forge.textPrimary),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Icon(Icons.Outlined.InstallMobile, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Install", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                            }

                                            OutlinedButton(
                                                onClick = onInspectCompiledApk,
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .testTag("analyze_compiled_apk_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, ForgeEmeraldAccent),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Text("Analyze", color = ForgeEmeraldAccent, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        val uri = FileProvider.getUriForFile(
                                                            context,
                                                            "${context.packageName}.fileprovider",
                                                            compiledApkFile
                                                        )
                                                        val share = Intent(Intent.ACTION_SEND).apply {
                                                            type = "application/vnd.android.package-archive"
                                                            putExtra(Intent.EXTRA_STREAM, uri)
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        context.startActivity(Intent.createChooser(share, "Share APK"))
                                                    }.onFailure {
                                                        onShowMessage("Unable to open share chooser for this APK.")
                                                    }
                                                },
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .testTag("share_compiled_apk_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, ForgeInputBorder),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Icon(Icons.Outlined.Share, contentDescription = "Share APK", tint = ForgeCyan, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Share", color = ForgeCyan, fontSize = 12.5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // STRUCTURED BUILD ERROR MANAGEMENT (Exact File, Line Number & Jump-to-Editor)
                if (structuredBuildErrors.isNotEmpty()) {
                    item {
                        ForgeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = ForgeError, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Build Diagnostics (${structuredBuildErrors.size})", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                }
                                TextButton(
                                    onClick = {
                                        if (buildMode == BuildMode.LOCAL) onRunFullLocalBuild()
                                        else if (activeProject != null && selectedRepo != null) onUploadActiveProject(activeProject, false)
                                        else onRunLocalCheck()
                                    },
                                    modifier = Modifier.testTag("diagnostics_rebuild_button")
                                ) {
                                    Text("Rebuild", color = ForgeCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                structuredBuildErrors.take(15).forEach { err ->
                                    val isWarn = err.severity.equals("WARNING", true)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isWarn) ForgeAmberBadgeBg else ForgeErrorBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isWarn) ForgeAmber.copy(alpha = 0.4f) else ForgeError.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = buildString {
                                                        append(err.filePath)
                                                        if (err.lineNumber != null) append(" : Line ${err.lineNumber}")
                                                    },
                                                    color = if (isWarn) ForgeAmber else ForgeError,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (activeProject != null) {
                                                    TextButton(
                                                        onClick = { onOpenFileInEditor(err.filePath, err.lineNumber) },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                                    ) {
                                                        Icon(Icons.Outlined.Code, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Open Line", color = ForgeCyan, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = err.message,
                                                color = forge.textPrimary,
                                                fontSize = 12.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // AI BUILD ERROR FIX SECTION (Gemini / Groq)
                item {
                    val activeAiConnected = when (selectedEngine) {
                        AiEngine.GEMINI -> geminiState.status is ConnectionStatus.Connected
                        AiEngine.GROQ -> groqState.status is ConnectionStatus.Connected
                    }
                    ForgeCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = ForgeCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AI Build Error Diagnosis", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                Text("Explain & patch Gradle, Kotlin, Java, or XML errors", color = forge.textSecondary, fontSize = 12.5.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AiEngineChip(
                                selected = selectedEngine == AiEngine.GEMINI,
                                label = "Gemini",
                                icon = { GeminiBrandIcon(size = 15.dp, tint = if (selectedEngine == AiEngine.GEMINI) Color.White else ForgeCyan) },
                                onClick = { onSelectEngine(AiEngine.GEMINI) }
                            )
                            AiEngineChip(
                                selected = selectedEngine == AiEngine.GROQ,
                                label = "Groq (free)",
                                icon = { GroqBrandIcon(size = 15.dp) },
                                onClick = { onSelectEngine(AiEngine.GROQ) }
                            )
                        }

                        if (!activeAiConnected) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ForgeAmberBadgeBg
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${selectedEngine.label} API key not verified (compiler works offline too).",
                                        color = ForgeAmber,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onOpenSettings) {
                                        Text("Configure", color = ForgeCyan, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = buildErrorInput,
                            onValueChange = onBuildErrorInputChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .testTag("build_error_log_input"),
                            placeholder = {
                                Text(
                                    "Paste Gradle / Kotlin / compiler error output here, or run a build above to auto-capture logs...",
                                    fontSize = 13.sp,
                                    color = forge.textMuted
                                )
                            },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ForgeCyan,
                                unfocusedBorderColor = ForgeInputBorder,
                                focusedTextColor = forge.textPrimary,
                                unfocusedTextColor = forge.textPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { onAnalyzeBuildError(buildErrorInput) },
                            enabled = buildErrorInput.isNotBlank() && !isAiAnalyzing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("analyze_error_ai_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = Color(0xFF06131E))
                        ) {
                            if (isAiAnalyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF06131E))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyzing with ${selectedEngine.label}...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyze & Generate Fix", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (aiAnalysis != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = forge.cardElevated,
                                border = BorderStroke(1.dp, forge.cardBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${aiAnalysis.engine.label} (${aiAnalysis.modelUsed})",
                                        color = ForgeCyan,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(aiAnalysis.errorSummary, color = forge.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                    Text(aiAnalysis.simpleExplanation, color = forge.textSecondary, fontSize = 13.sp)
                                    Text("Fix Steps:", color = ForgeEmeraldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(aiAnalysis.stepByStepFix, color = forge.textPrimary, fontSize = 12.5.sp)

                                    if (!aiAnalysis.correctedCode.isNullOrBlank()) {
                                        val fileAndLine = buildString {
                                            append(aiAnalysis.suggestedTargetFile ?: "snippet")
                                            if (aiAnalysis.suggestedLineNumber != null) {
                                                append(" : Line ${aiAnalysis.suggestedLineNumber}")
                                            }
                                        }
                                        Text(
                                            text = "Suggested Patch ($fileAndLine):",
                                            color = ForgeAmber,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Surface(
                                            color = forge.background,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = aiAnalysis.correctedCode,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.5.sp,
                                                color = forge.textPrimary,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onApplyAndVerifyAiFix,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(46.dp)
                                                    .testTag("apply_ai_fix_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ForgeEmeraldButton, contentColor = forge.textPrimary)
                                            ) {
                                                Icon(Icons.Outlined.Verified, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Apply Fix", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    if (buildMode == BuildMode.LOCAL) onRunFullLocalBuild()
                                                    else if (activeProject != null && selectedRepo != null) onUploadActiveProject(activeProject, false)
                                                    else onRunLocalCheck()
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(46.dp)
                                                    .testTag("rebuild_after_fix_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, ForgeCyan)
                                            ) {
                                                Icon(Icons.Outlined.Build, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Rebuild APK", color = ForgeCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                        }
                                    }

                                    if (!aiAnalysis.verificationNote.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (aiAnalysis.isVerified) ForgeTealBadgeBg else ForgeAmberBadgeBg
                                        ) {
                                            Text(
                                                text = if (aiAnalysis.isVerified) {
                                                    "Verified: ${aiAnalysis.verificationNote}"
                                                } else {
                                                    "Verification Pending: ${aiAnalysis.verificationNote}"
                                                },
                                                color = if (aiAnalysis.isVerified) ForgeEmeraldAccent else ForgeAmber,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateRepoDialog) {
        AlertDialog(
            onDismissRequest = { showCreateRepoDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("Create GitHub Repository", color = forge.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "DroidForge will create this repository, upload your project files + build workflow, and trigger GitHub Actions.",
                        color = forge.textSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = newRepoName,
                        onValueChange = { newRepoName = it },
                        label = { Text("Repository Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForgeCyan,
                            unfocusedBorderColor = ForgeInputBorder,
                            focusedTextColor = forge.textPrimary,
                            unfocusedTextColor = forge.textPrimary
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = newRepoPrivate, onCheckedChange = { newRepoPrivate = it })
                        Text("Make repository private", color = forge.textPrimary, fontSize = 13.5.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCreateRepoDialog = false
                        onCreateRepoAndUpload(newRepoName, newRepoPrivate)
                    }
                ) {
                    Text("Create & Build", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRepoDialog = false }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }

    if (showRenameApkDialog && compiledApkFile != null) {
        var newName by remember(compiledApkFile.name) { mutableStateOf(compiledApkFile.name.removeSuffix(".apk")) }
        AlertDialog(
            onDismissRequest = { showRenameApkDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("Rename Compiled APK", color = forge.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("APK Filename") },
                    suffix = { Text(".apk", color = forge.textMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForgeCyan,
                        unfocusedBorderColor = ForgeInputBorder,
                        focusedTextColor = forge.textPrimary,
                        unfocusedTextColor = forge.textPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRenameApkDialog = false
                    onRenameCompiledApk(newName)
                }) {
                    Text("Rename", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameApkDialog = false }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun BuildModeTile(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val forge = LocalForgeColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ForgeTealBadgeBg else forge.cardElevated,
        border = BorderStroke(1.dp, if (selected) ForgeEmeraldAccent else forge.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ForgeEmeraldAccent else forge.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    color = if (selected) ForgeEmeraldAccent else forge.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    color = forge.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AiEngineChip(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val forge = LocalForgeColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ForgeEmeraldFill else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color.White else forge.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
