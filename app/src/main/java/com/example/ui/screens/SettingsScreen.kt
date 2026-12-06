package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ApiProvider
import com.example.data.model.AppThemeStyle
import com.example.data.model.BuildMode
import com.example.data.model.BuildVariant
import com.example.data.model.ConnectionStatus
import com.example.data.model.GradleConfig
import com.example.data.model.ProviderUiState
import com.example.data.model.SdkConfig
import com.example.data.model.SigningConfig
import com.example.data.model.ToolchainAuditReport
import com.example.ui.components.GeminiBrandIcon
import com.example.ui.components.GitHubBrandIcon
import com.example.ui.components.GroqBrandIcon
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeBlueBadgeBg
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeError
import com.example.ui.theme.ForgeErrorBg
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.ForgeTealBadgeBg
import com.example.ui.theme.LocalForgeColors

@Composable
fun SettingsScreen(
    githubState: ProviderUiState,
    geminiState: ProviderUiState,
    groqState: ProviderUiState,
    currentTheme: AppThemeStyle,
    buildMode: BuildMode,
    buildVariant: BuildVariant,
    sdkConfig: SdkConfig,
    gradleConfig: GradleConfig,
    signingConfig: SigningConfig,
    toolchainReport: ToolchainAuditReport?,
    isKeyStoreActive: Boolean,
    onSelectTheme: (AppThemeStyle) -> Unit,
    onSelectBuildMode: (BuildMode) -> Unit,
    onSelectBuildVariant: (BuildVariant) -> Unit,
    onSaveSdkConfig: (SdkConfig) -> Unit,
    onSaveGradleConfig: (GradleConfig) -> Unit,
    onSaveSigningConfig: (Boolean, String, String, String?, String?) -> Unit,
    onClearSigningPasswords: () -> Unit,
    onOpenApiSettings: (ApiProvider) -> Unit,
    onWipeAllKeys: () -> Unit,
    onClearProjectCache: () -> Unit,
    onClearBuildHistory: () -> Unit,
    onBack: () -> Unit
) {
    val forge = LocalForgeColors.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showBuildModeDialog by remember { mutableStateOf(false) }
    var showSdkDialog by remember { mutableStateOf(false) }
    var showGradleDialog by remember { mutableStateOf(false) }
    var showSigningDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var confirmWipeKeys by remember { mutableStateOf(false) }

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
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 44.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = forge.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.headlineMedium,
                                color = forge.textPrimary
                            )
                            Text(
                                text = "SDK, Gradle, signing, API tokens & security",
                                style = MaterialTheme.typography.bodySmall,
                                color = forge.textSecondary
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "API CONFIGURATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = forge.textMuted,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_github_api",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeTealBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                GitHubBrandIcon(size = 20.dp, tint = ForgeEmeraldAccent)
                            }
                        },
                        title = "GitHub API Token",
                        subtitle = statusLabel(githubState.status, "Optional Cloud Build repository & Actions token"),
                        statusColor = statusColor(githubState.status),
                        onClick = { onOpenApiSettings(ApiProvider.GITHUB) }
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_gemini_api",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeBlueBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                GeminiBrandIcon(size = 20.dp, tint = ForgeCyan)
                            }
                        },
                        title = "Gemini API Key",
                        subtitle = statusLabel(geminiState.status, "AI Code Assistant & Build Diagnosis"),
                        statusColor = statusColor(geminiState.status),
                        onClick = { onOpenApiSettings(ApiProvider.GEMINI) }
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_groq_api",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeTealBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                GroqBrandIcon(size = 20.dp)
                            }
                        },
                        title = "Groq API Key",
                        subtitle = statusLabel(groqState.status, "Alternative fast LLM inference key"),
                        statusColor = statusColor(groqState.status),
                        onClick = { onOpenApiSettings(ApiProvider.GROQ) }
                    )
                }

                item {
                    Text(
                        text = "BUILD & COMPILER CONFIGURATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = forge.textMuted,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_android_sdk",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeBlueBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Android, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(20.dp))
                            }
                        },
                        title = "Android SDK & Toolchain Paths",
                        subtitle = if (toolchainReport?.isReadyForLocalApkBuild == true) {
                            "Ready • compileSdk ${sdkConfig.compileSdk} • Build Tools ${sdkConfig.buildToolsVersion}"
                        } else {
                            "compileSdk ${sdkConfig.compileSdk} • ${toolchainReport?.missingRequired?.size ?: 0} tool(s) missing locally"
                        },
                        statusColor = if (toolchainReport?.isReadyForLocalApkBuild == true) ForgeEmeraldAccent else ForgeAmber,
                        onClick = { showSdkDialog = true }
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_gradle_config",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeTealBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.SettingsApplications, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(20.dp))
                            }
                        },
                        title = "Gradle Configuration",
                        subtitle = "Gradle ${gradleConfig.gradleVersion} • ${if (gradleConfig.autoTuneResources) "Auto-Tuned Heap" else "-Xmx${gradleConfig.maxHeapMb}m"}${if (gradleConfig.offlineMode) " • Offline" else ""}",
                        statusColor = forge.textSecondary,
                        onClick = { showGradleDialog = true }
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_build_mode",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeBlueBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Build, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(20.dp))
                            }
                        },
                        title = "Default Build Mode & Variant",
                        subtitle = "${buildMode.label} • ${buildVariant.label} (${buildVariant.gradleTask})",
                        statusColor = ForgeCyan,
                        onClick = { showBuildModeDialog = true }
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_signing_config",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeTealBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Key, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(20.dp))
                            }
                        },
                        title = "APK Signing Configuration",
                        subtitle = if (signingConfig.useCustomReleaseKeystore) {
                            "Release Keystore: ${signingConfig.keyAlias}${if (signingConfig.hasSavedPasswords) " (Passwords Encrypted)" else ""}"
                        } else {
                            "Standard Debug Keystore active"
                        },
                        statusColor = if (signingConfig.useCustomReleaseKeystore) ForgeEmeraldAccent else forge.textSecondary,
                        onClick = { showSigningDialog = true }
                    )
                }

                item {
                    Text(
                        text = "APPLICATION & SECURITY",
                        style = MaterialTheme.typography.labelMedium,
                        color = forge.textMuted,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_app_theme",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeBlueBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = ForgeCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        title = "Theme Settings",
                        subtitle = currentTheme.title,
                        statusColor = forge.textSecondary,
                        onClick = { showThemeDialog = true }
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_security",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeTealBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Security,
                                    contentDescription = null,
                                    tint = ForgeEmeraldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        title = "Security & Storage Settings",
                        subtitle = if (isKeyStoreActive) "Android KeyStore AES-256-GCM active" else "Encrypted local key storage",
                        statusColor = ForgeEmeraldAccent,
                        onClick = { showSecurityDialog = true }
                    )
                }

                item {
                    SettingsRowCard(
                        testTag = "settings_app_info",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ForgeBlueBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = ForgeCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        title = "App Information",
                        subtitle = "DroidForge v1.0.0 • Independent Android APK IDE",
                        statusColor = forge.textSecondary,
                        onClick = { showInfoDialog = true }
                    )
                }
            }
        }
    }

    // Android SDK Dialog
    if (showSdkDialog) {
        var sdkPath by remember { mutableStateOf(sdkConfig.sdkPath) }
        var jdkPath by remember { mutableStateOf(sdkConfig.jdkPath) }
        var gradleHome by remember { mutableStateOf(sdkConfig.gradleHome) }
        var buildTools by remember { mutableStateOf(sdkConfig.buildToolsVersion) }
        var compileSdkText by remember { mutableStateOf(sdkConfig.compileSdk.toString()) }
        var minSdkText by remember { mutableStateOf(sdkConfig.minSdk.toString()) }

        AlertDialog(
            onDismissRequest = { showSdkDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("Android SDK Configuration", color = forge.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Set custom paths for your on-device SDK, JDK, and Gradle installation (e.g., /data/data/... or Termux prefix).",
                        color = forge.textSecondary,
                        fontSize = 12.sp
                    )
                    SettingsDialogField("ANDROID_HOME / SDK Path", sdkPath, { sdkPath = it }, "/data/local/android-sdk")
                    SettingsDialogField("JAVA_HOME / JDK Path", jdkPath, { jdkPath = it }, "/usr/lib/jvm/java-17")
                    SettingsDialogField("GRADLE_HOME Path", gradleHome, { gradleHome = it }, "/opt/gradle")
                    SettingsDialogField("Build Tools Version", buildTools, { buildTools = it }, "35.0.0")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            SettingsDialogField("Compile SDK", compileSdkText, { compileSdkText = it }, "35")
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            SettingsDialogField("Min SDK", minSdkText, { minSdkText = it }, "24")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveSdkConfig(
                        SdkConfig(
                            sdkPath = sdkPath.trim(),
                            jdkPath = jdkPath.trim(),
                            gradleHome = gradleHome.trim(),
                            buildToolsVersion = buildTools.trim().ifBlank { "35.0.0" },
                            compileSdk = compileSdkText.toIntOrNull()?.coerceIn(21, 36) ?: 35,
                            minSdk = minSdkText.toIntOrNull()?.coerceIn(21, 35) ?: 24
                        )
                    )
                    showSdkDialog = false
                }) {
                    Text("Save SDK Config", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSdkDialog = false }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }

    // Gradle Configuration Dialog
    if (showGradleDialog) {
        var gradleVer by remember { mutableStateOf(gradleConfig.gradleVersion) }
        var maxHeap by remember { mutableStateOf(gradleConfig.maxHeapMb.toString()) }
        var autoTune by remember { mutableStateOf(gradleConfig.autoTuneResources) }
        var offline by remember { mutableStateOf(gradleConfig.offlineMode) }
        var parallel by remember { mutableStateOf(gradleConfig.parallelBuild) }
        var daemon by remember { mutableStateOf(gradleConfig.daemonEnabled) }

        AlertDialog(
            onDismissRequest = { showGradleDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("Gradle Configuration", color = forge.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsDialogField("Gradle Version", gradleVer, { gradleVer = it }, "8.10.2")
                    SettingsDialogField("Max JVM Heap (MB)", maxHeap, { maxHeap = it }, "1536")
                    SettingsSwitchRow("Auto-Tune Heap & Workers to Device RAM/CPU", autoTune) { autoTune = it }
                    SettingsSwitchRow("Offline Mode (--offline)", offline) { offline = it }
                    SettingsSwitchRow("Parallel Execution (--parallel)", parallel) { parallel = it }
                    SettingsSwitchRow("Keep Gradle Daemon Alive", daemon) { daemon = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveGradleConfig(
                        GradleConfig(
                            gradleVersion = gradleVer.trim().ifBlank { "8.10.2" },
                            maxHeapMb = maxHeap.toIntOrNull()?.coerceIn(256, 8192) ?: 1536,
                            autoTuneResources = autoTune,
                            offlineMode = offline,
                            parallelBuild = parallel,
                            daemonEnabled = daemon
                        )
                    )
                    showGradleDialog = false
                }) {
                    Text("Save Gradle Config", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGradleDialog = false }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }

    // Build Mode & Variant Dialog
    if (showBuildModeDialog) {
        AlertDialog(
            onDismissRequest = { showBuildModeDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("Build Mode & Variant", color = forge.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Default Build Mode", color = ForgeCyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    BuildMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectBuildMode(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = buildMode == mode,
                                onClick = { onSelectBuildMode(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = ForgeCyan)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(mode.label, color = forge.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                Text(mode.description, color = forge.textSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }

                    Text("Default APK Variant", color = ForgeCyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    BuildVariant.entries.forEach { variant ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectBuildVariant(variant) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = buildVariant == variant,
                                onClick = { onSelectBuildVariant(variant) },
                                colors = RadioButtonDefaults.colors(selectedColor = ForgeEmeraldAccent)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("${variant.label} APK", color = forge.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                Text("Gradle task: ${variant.gradleTask}", color = forge.textSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBuildModeDialog = false }) {
                    Text("Done", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Signing Configuration Dialog
    if (showSigningDialog) {
        var useCustom by remember { mutableStateOf(signingConfig.useCustomReleaseKeystore) }
        var keystorePath by remember { mutableStateOf(signingConfig.keystorePath) }
        var keyAlias by remember { mutableStateOf(signingConfig.keyAlias) }
        var storePassword by remember { mutableStateOf("") }
        var keyPassword by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSigningDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("APK Signing Configuration", color = forge.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Passwords are encrypted with Android KeyStore AES-256-GCM and redacted from all build logs.",
                        color = forge.textSecondary,
                        fontSize = 12.sp
                    )
                    SettingsSwitchRow("Use Custom Release Keystore (.jks/.keystore)", useCustom) { useCustom = it }
                    SettingsDialogField("Keystore File Path", keystorePath, { keystorePath = it }, "/path/to/release.jks")
                    SettingsDialogField("Key Alias", keyAlias, { keyAlias = it }, "release")
                    OutlinedTextField(
                        value = storePassword,
                        onValueChange = { storePassword = it },
                        label = { Text(if (signingConfig.hasSavedPasswords) "New Store Password (saved)" else "Keystore Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForgeCyan,
                            unfocusedBorderColor = ForgeInputBorder,
                            focusedTextColor = forge.textPrimary,
                            unfocusedTextColor = forge.textPrimary
                        )
                    )
                    OutlinedTextField(
                        value = keyPassword,
                        onValueChange = { keyPassword = it },
                        label = { Text(if (signingConfig.hasSavedPasswords) "New Key Password (saved)" else "Key Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForgeCyan,
                            unfocusedBorderColor = ForgeInputBorder,
                            focusedTextColor = forge.textPrimary,
                            unfocusedTextColor = forge.textPrimary
                        )
                    )
                    if (signingConfig.hasSavedPasswords) {
                        TextButton(onClick = {
                            onClearSigningPasswords()
                            showSigningDialog = false
                        }) {
                            Text("Clear Saved Signing Passwords", color = ForgeError, fontSize = 12.5.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveSigningConfig(
                        useCustom,
                        keystorePath.trim(),
                        keyAlias.trim().ifBlank { "release" },
                        storePassword.takeIf { it.isNotBlank() },
                        keyPassword.takeIf { it.isNotBlank() }
                    )
                    showSigningDialog = false
                }) {
                    Text("Save Signing Config", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSigningDialog = false }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = forge.cardSurface,
            titleContentColor = forge.textPrimary,
            textContentColor = forge.textSecondary,
            title = { Text("Select App Theme") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeStyle.entries.forEach { style ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectTheme(style)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentTheme == style,
                                onClick = {
                                    onSelectTheme(style)
                                    showThemeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = ForgeCyan)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(style.title, color = forge.textPrimary, fontWeight = FontWeight.SemiBold)
                                Text(style.description, color = forge.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = ForgeCyan)
                }
            }
        )
    }

    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            containerColor = forge.cardSurface,
            titleContentColor = forge.textPrimary,
            textContentColor = forge.textSecondary,
            title = { Text("Security & Storage") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = ForgeEmeraldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "All API tokens and signing passwords are encrypted using Android KeyStore AES-256-GCM and redacted from logs and source files.",
                            fontSize = 13.sp,
                            color = forge.textSecondary
                        )
                    }

                    Button(
                        onClick = {
                            onClearProjectCache()
                            showSecurityDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = forge.cardElevated,
                            contentColor = forge.textPrimary
                        )
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Local Project Cache")
                    }

                    Button(
                        onClick = {
                            onClearBuildHistory()
                            showSecurityDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = forge.cardElevated,
                            contentColor = forge.textPrimary
                        )
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Build History Logs")
                    }

                    Button(
                        onClick = {
                            showSecurityDialog = false
                            confirmWipeKeys = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForgeErrorBg,
                            contentColor = ForgeError
                        )
                    ) {
                        Text("Delete All Stored Keys & Passwords", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSecurityDialog = false }) {
                    Text("Done", color = ForgeCyan)
                }
            }
        )
    }

    if (confirmWipeKeys) {
        AlertDialog(
            onDismissRequest = { confirmWipeKeys = false },
            containerColor = forge.cardSurface,
            title = { Text("Delete All Keys & Passwords?", color = forge.textPrimary) },
            text = {
                Text(
                    "This permanently disconnects GitHub, Gemini, and Groq and removes all encrypted tokens and signing passwords from this device.",
                    color = forge.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onWipeAllKeys()
                        confirmWipeKeys = false
                    }
                ) {
                    Text("Delete Keys", color = ForgeError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipeKeys = false }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("About DroidForge", color = forge.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DroidForge v1.0.0", color = ForgeCyan, fontWeight = FontWeight.Bold)
                    Text(
                        "Independent Android Project Studio, Local/Cloud APK Compiler, Manifest & Binary Inspector, Live HTML Sandbox, Website-to-APK Generator, and AI Build Assistant.",
                        color = forge.textSecondary,
                        fontSize = 13.5.sp
                    )
                    Text(
                        "Package ID: com.aistudio.droidforge.kxmpzq",
                        color = forge.textMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        "Privacy: Your GitHub, Gemini, Groq keys and keystore credentials remain encrypted on your device and are never included in project archives or build logs.",
                        color = forge.textMuted,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Close", color = ForgeCyan)
                }
            }
        )
    }
}

@Composable
private fun SettingsDialogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val forge = LocalForgeColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, color = forge.textMuted, fontSize = 12.sp) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ForgeCyan,
            unfocusedBorderColor = ForgeInputBorder,
            focusedTextColor = forge.textPrimary,
            unfocusedTextColor = forge.textPrimary
        )
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val forge = LocalForgeColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = forge.textPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ForgeCyan)
        )
    }
}

@Composable
private fun SettingsRowCard(
    testTag: String,
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String,
    statusColor: Color,
    onClick: () -> Unit
) {
    val forge = LocalForgeColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = forge.cardSurface,
        border = BorderStroke(1.dp, forge.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = forge.textPrimary,
                    fontSize = 15.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = forge.textMuted
            )
        }
    }
}

private fun statusLabel(status: ConnectionStatus, fallback: String): String = when (status) {
    ConnectionStatus.NotConfigured -> fallback
    ConnectionStatus.SavedUnverified -> "Key saved • Tap to connect & verify"
    ConnectionStatus.Checking -> "Verifying connection..."
    is ConnectionStatus.Connected -> status.summary
    is ConnectionStatus.Error -> "Error: ${status.message}"
}

@Composable
private fun statusColor(status: ConnectionStatus) = when (status) {
    ConnectionStatus.NotConfigured -> LocalForgeColors.current.textSecondary
    ConnectionStatus.SavedUnverified -> ForgeAmber
    ConnectionStatus.Checking -> ForgeCyan
    is ConnectionStatus.Connected -> ForgeEmeraldAccent
    is ConnectionStatus.Error -> ForgeError
}
