package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceResourcesSnapshot
import com.example.data.model.ImportedProject
import com.example.data.model.NewProjectConfig
import com.example.data.model.NewProjectTemplate
import com.example.data.model.ProjectType
import com.example.data.model.ToolchainAuditReport
import com.example.domain.WebsiteApkGenerator
import com.example.ui.theme.CyanBlueGradient
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeAmberBadgeBg
import com.example.ui.theme.ForgeBlueBadgeBg
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeEmeraldButton
import com.example.ui.theme.ForgeError
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.ForgeTealBadgeBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalForgeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    savedProjects: List<ImportedProject>,
    buildHistoryCount: Int,
    deviceResources: DeviceResourcesSnapshot,
    toolchainReport: ToolchainAuditReport?,
    onCreateNewProject: (NewProjectConfig) -> Unit,
    onImportZipClick: () -> Unit,
    onImportApkClick: () -> Unit,
    onImportHtmlClick: () -> Unit,
    onOpenHtmlRunnerClick: () -> Unit,
    onOpenApkAnalyzerClick: () -> Unit,
    onOpenBuildApkClick: () -> Unit,
    onOpenBuildHistoryClick: () -> Unit,
    onOpenWebsiteToApkClick: () -> Unit,
    onOpenProjectDetail: (ImportedProject) -> Unit,
    onDeleteProject: (ImportedProject) -> Unit,
    onOpenSettings: () -> Unit
) {
    val forge = LocalForgeColors.current
    var showCapabilitiesSheet by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showOpenProjectSheet by remember { mutableStateOf(false) }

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
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 44.dp,
                    bottom = 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Header Bar
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ForgeBlueBadgeBg)
                                    .border(1.dp, forge.cardBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Android,
                                    contentDescription = "DroidForge Logo",
                                    tint = ForgeCyan,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "DroidForge",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = forge.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Independent Android IDE & APK Compiler",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = forge.textSecondary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Settings",
                                    tint = forge.textPrimary
                                )
                            }
                            IconButton(
                                onClick = { showCapabilitiesSheet = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("capabilities_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Capabilities",
                                    tint = forge.textSecondary
                                )
                            }
                        }
                    }
                }

                // Device Resource & Engine Status Pill
                item {
                    val sdkReady = toolchainReport?.isReadyForLocalApkBuild == true
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = forge.cardSurface,
                        border = BorderStroke(1.dp, forge.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Outlined.Memory,
                                    contentDescription = null,
                                    tint = ForgeCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "RAM ${deviceResources.availableRamMb}MB/${deviceResources.totalRamMb}MB • ${deviceResources.cpuCores} Cores • ${deviceResources.availableStorageMb}MB Free",
                                    color = forge.textSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sdkReady) ForgeTealBadgeBg else ForgeAmberBadgeBg)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (sdkReady) "SDK Ready" else "SDK Check",
                                    color = if (sdkReady) ForgeEmeraldAccent else ForgeAmber,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Hero Card: New Project, Open Project & Import ZIP
                item {
                    ForgeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            CircularIconBadge(
                                icon = Icons.Outlined.Code,
                                bgColor = ForgeBlueBadgeBg,
                                iconTint = ForgeCyan
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Android Studio Workspace",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = forge.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Create Kotlin/Java Gradle apps, open workspace projects, or import Android/Flutter/Web ZIP archives.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = forge.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Primary Row: New Project + Open Project
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyanBlueGradient)
                                    .clickable { showNewProjectDialog = true }
                                    .testTag("new_project_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddBox,
                                        contentDescription = null,
                                        tint = Color(0xFF06131E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "New Project",
                                        color = Color(0xFF06131E),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            Button(
                                onClick = { showOpenProjectSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_project_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForgeEmeraldButton,
                                    contentColor = forge.textPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = ForgeEmeraldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Open (${savedProjects.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Import Row: Import ZIP, Import APK, Import HTML
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onImportZipClick,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(46.dp)
                                    .testTag("import_zip_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ForgeInputBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Import ZIP", color = ForgeCyan, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onImportApkClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("import_apk_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ForgeInputBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Outlined.Android, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("APK", color = forge.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onImportHtmlClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("import_html_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ForgeInputBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("HTML", color = forge.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }

                // Studio Grid Row 1: Build APK & Build History
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioActionTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("build_apk_card"),
                            icon = Icons.Outlined.Build,
                            badgeBg = ForgeBlueBadgeBg,
                            iconTint = ForgeCyan,
                            title = "Build APK",
                            subtitle = "Local Engine & Cloud Build",
                            onClick = onOpenBuildApkClick
                        )
                        StudioActionTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("build_history_card"),
                            icon = Icons.Outlined.History,
                            badgeBg = ForgeTealBadgeBg,
                            iconTint = ForgeEmeraldAccent,
                            title = "Build History",
                            subtitle = "$buildHistoryCount build(s) & APK manager",
                            onClick = onOpenBuildHistoryClick
                        )
                    }
                }

                // Studio Grid Row 2: Live HTML Runner & APK Analyzer
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioActionTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_html_runner_card"),
                            icon = Icons.Outlined.PlayArrow,
                            badgeBg = ForgeAmberBadgeBg,
                            iconTint = ForgeAmber,
                            title = "HTML Sandbox",
                            subtitle = "Live WebView & console",
                            onClick = onOpenHtmlRunnerClick
                        )
                        StudioActionTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apk_analyzer_button"),
                            icon = Icons.Outlined.Handyman,
                            badgeBg = ForgeBlueBadgeBg,
                            iconTint = ForgeCyan,
                            title = "APK Analyzer",
                            subtitle = "Manifest, DEX & ABIs",
                            onClick = onOpenApkAnalyzerClick
                        )
                    }
                }

                // Card 3: Website to APK
                item {
                    ForgeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            CircularIconBadge(
                                icon = Icons.Outlined.Language,
                                bgColor = ForgeBlueBadgeBg,
                                iconTint = ForgeCyan
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Website to APK",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = forge.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Generate a complete Android Gradle WebView project from any website URL.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = forge.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onOpenWebsiteToApkClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("website_to_apk_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForgeEmeraldButton,
                                contentColor = forge.textPrimary
                            )
                        ) {
                            Text(
                                text = "Create from Website",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            )
                        }
                    }
                }

                // Recent Projects Section
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Projects",
                            style = MaterialTheme.typography.titleMedium,
                            color = forge.textPrimary
                        )
                        if (savedProjects.isNotEmpty()) {
                            TextButton(onClick = { showOpenProjectSheet = true }) {
                                Text("View All", color = ForgeCyan, fontSize = 13.sp)
                            }
                        }
                    }
                }

                if (savedProjects.isEmpty()) {
                    item {
                        ForgeCard {
                            Text(
                                text = "No projects yet. Tap 'New Project' or 'Import ZIP' to start building.",
                                color = forge.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    items(savedProjects.take(5), key = { it.id }) { project ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically()
                        ) {
                            ProjectRowCard(
                                project = project,
                                onClick = { onOpenProjectDetail(project) },
                                onDelete = { onDeleteProject(project) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = { cfg ->
                showNewProjectDialog = false
                onCreateNewProject(cfg)
            }
        )
    }

    if (showOpenProjectSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOpenProjectSheet = false },
            containerColor = forge.background,
            contentColor = forge.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Open Workspace Project", style = MaterialTheme.typography.titleLarge, color = forge.textPrimary)
                if (savedProjects.isEmpty()) {
                    Text("No saved projects on device yet. Create a new project or import a ZIP.", color = forge.textSecondary)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedProjects.forEach { proj ->
                            ProjectRowCard(
                                project = proj,
                                onClick = {
                                    showOpenProjectSheet = false
                                    onOpenProjectDetail(proj)
                                },
                                onDelete = { onDeleteProject(proj) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showCapabilitiesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCapabilitiesSheet = false },
            containerColor = forge.background,
            contentColor = forge.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DroidForge Capabilities",
                    style = MaterialTheme.typography.titleLarge,
                    color = forge.textPrimary
                )
                CapabilityCard(
                    icon = Icons.Outlined.Code,
                    badgeBg = ForgeBlueBadgeBg,
                    iconTint = ForgeCyan,
                    title = "Independent Android IDE",
                    description = "Create Kotlin Compose, Kotlin Views, Java, or WebView projects with full file/folder editing & auto-save."
                )
                CapabilityCard(
                    icon = Icons.Outlined.Build,
                    badgeBg = ForgeTealBadgeBg,
                    iconTint = ForgeEmeraldAccent,
                    title = "Local Engine + GitHub Actions Cloud",
                    description = "Audits local SDK, Build Tools & RAM/CPU resources, and supports independent GitHub Actions Debug/Release APK builds."
                )
                CapabilityCard(
                    icon = Icons.Outlined.Android,
                    badgeBg = ForgeAmberBadgeBg,
                    iconTint = ForgeAmber,
                    title = "APK Manager & Binary Analyzer",
                    description = "Save build history, view logs, rename/share/install APKs, and inspect manifests, DEX & native ABIs."
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (NewProjectConfig) -> Unit
) {
    val forge = LocalForgeColors.current
    var appName by remember { mutableStateOf("MyDroidApp") }
    var packageName by remember { mutableStateOf("com.droidforge.mydroidapp") }
    var selectedTemplate by remember { mutableStateOf(NewProjectTemplate.KOTLIN_COMPOSE) }
    var minSdkText by remember { mutableStateOf("24") }
    var targetSdkText by remember { mutableStateOf("35") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = forge.cardSurface,
        title = { Text("Create New Android Project", color = forge.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = appName,
                    onValueChange = {
                        appName = it
                        val slug = it.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "app" }
                        packageName = "com.droidforge.$slug"
                    },
                    label = { Text("App Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForgeCyan,
                        unfocusedBorderColor = ForgeInputBorder,
                        focusedTextColor = forge.textPrimary,
                        unfocusedTextColor = forge.textPrimary
                    )
                )
                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Package Name") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier.fillMaxWidth().testTag("new_project_pkg_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForgeCyan,
                        unfocusedBorderColor = ForgeInputBorder,
                        focusedTextColor = forge.textPrimary,
                        unfocusedTextColor = forge.textPrimary
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minSdkText,
                        onValueChange = { minSdkText = it.filter(Char::isDigit).take(2) },
                        label = { Text("minSdk") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForgeCyan,
                            unfocusedBorderColor = ForgeInputBorder,
                            focusedTextColor = forge.textPrimary,
                            unfocusedTextColor = forge.textPrimary
                        )
                    )
                    OutlinedTextField(
                        value = targetSdkText,
                        onValueChange = { targetSdkText = it.filter(Char::isDigit).take(2) },
                        label = { Text("targetSdk") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForgeCyan,
                            unfocusedBorderColor = ForgeInputBorder,
                            focusedTextColor = forge.textPrimary,
                            unfocusedTextColor = forge.textPrimary
                        )
                    )
                }

                Text("Project Template", color = ForgeCyan, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                NewProjectTemplate.entries.forEach { tmpl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTemplate = tmpl }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedTemplate == tmpl,
                            onClick = { selectedTemplate = tmpl },
                            colors = RadioButtonDefaults.colors(selectedColor = ForgeCyan)
                        )
                        Column {
                            Text(tmpl.title, color = forge.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("${tmpl.language} • ${tmpl.subtitle}", color = forge.textSecondary, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minSdk = (minSdkText.toIntOrNull() ?: 24).coerceIn(21, 35)
                    val targetSdk = (targetSdkText.toIntOrNull() ?: 35).coerceIn(minSdk, 36)
                    onCreate(
                        NewProjectConfig(
                            appName = appName.ifBlank { "MyDroidApp" },
                            packageName = WebsiteApkGenerator.sanitizePackageName(packageName),
                            template = selectedTemplate,
                            minSdk = minSdk,
                            targetSdk = targetSdk
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = Color(0xFF06131E)),
                modifier = Modifier.testTag("confirm_create_project_button")
            ) {
                Text("Create Project", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = forge.textSecondary)
            }
        }
    )
}

@Composable
fun ForgeCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val forge = LocalForgeColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = forge.cardSurface,
        border = BorderStroke(1.dp, forge.cardBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            content()
        }
    }
}

@Composable
fun CircularIconBadge(
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun StudioActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    badgeBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val forge = LocalForgeColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = forge.cardSurface,
        border = BorderStroke(1.dp, forge.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = forge.textPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = forge.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CapabilityCard(
    icon: ImageVector,
    badgeBg: Color,
    iconTint: Color,
    title: String,
    description: String
) {
    val forge = LocalForgeColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = forge.cardSurface,
        border = BorderStroke(1.dp, forge.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = forge.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = forge.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ProjectRowCard(
    project: ImportedProject,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val forge = LocalForgeColors.current
    var confirmDelete by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = forge.cardSurface,
        border = BorderStroke(1.dp, forge.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when (project.type) {
                            ProjectType.WEB_HTML -> ForgeTealBadgeBg
                            ProjectType.ANDROID_GRADLE -> ForgeBlueBadgeBg
                            else -> ForgeAmberBadgeBg
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (project.type) {
                        ProjectType.WEB_HTML -> Icons.Outlined.Language
                        ProjectType.ANDROID_GRADLE -> Icons.Outlined.Android
                        else -> Icons.Outlined.Code
                    },
                    contentDescription = null,
                    tint = when (project.type) {
                        ProjectType.WEB_HTML -> ForgeEmeraldAccent
                        ProjectType.ANDROID_GRADLE -> ForgeCyan
                        else -> ForgeAmber
                    },
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = forge.textPrimary,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${project.type.badge} • ${project.files.count { !it.isDirectory }} files • ${formatBytes(project.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = forge.textSecondary
                )
            }
            IconButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete Project",
                    tint = forge.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open Project",
                tint = forge.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = forge.cardSurface,
            title = { Text("Delete '${project.name}'?", color = forge.textPrimary) },
            text = { Text("This removes all local project files from your DroidForge workspace.", color = forge.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text("Delete", color = ForgeError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }
}
