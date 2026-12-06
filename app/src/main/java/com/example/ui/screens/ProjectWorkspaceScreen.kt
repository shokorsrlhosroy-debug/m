package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiCodeReviewResult
import com.example.data.model.AiEngine
import com.example.data.model.ImportedProject
import com.example.data.model.ProjectFileNode
import com.example.data.model.ProjectType
import com.example.domain.ProjectImporter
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
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectWorkspaceScreen(
    project: ImportedProject?,
    scanIssues: List<String>,
    autoSaveEnabled: Boolean,
    editorJumpTarget: Pair<String, Int?>?,
    selectedEngine: AiEngine,
    aiCodeReview: AiCodeReviewResult?,
    isAiReviewingCode: Boolean,
    onToggleAutoSave: (Boolean) -> Unit,
    onSaveFile: (ImportedProject, String, String, Boolean) -> Unit,
    onCreateFile: (ImportedProject, String, String) -> Unit,
    onCreateFolder: (ImportedProject, String) -> Unit,
    onRenameEntry: (ImportedProject, String, String) -> Unit,
    onDeleteEntry: (ImportedProject, String) -> Unit,
    onAnalyzeCodeFile: (String, String, String) -> Unit,
    onClearCodeReview: () -> Unit,
    onClearJumpTarget: () -> Unit,
    onRunHtml: (ImportedProject) -> Unit,
    onWrapHtmlToApk: (ImportedProject) -> Unit,
    onOpenBuildApk: () -> Unit,
    onExportZip: (ImportedProject) -> Unit,
    onSendIssuesToAi: (String) -> Unit,
    onBack: () -> Unit
) {
    val forge = LocalForgeColors.current
    var selectedFile by remember(project?.id) { mutableStateOf<ProjectFileNode?>(null) }
    var highlightedLine by remember { mutableStateOf<Int?>(null) }
    var editorText by remember(selectedFile?.relativePath) {
        mutableStateOf(
            if (project != null && selectedFile != null) {
                ProjectImporter.readFileText(project.rootDirPath, selectedFile!!.relativePath)
            } else {
                ""
            }
        )
    }
    var lastSavedSnapshot by remember(selectedFile?.relativePath) { mutableStateOf(editorText) }
    var saveStatusLabel by remember { mutableStateOf("Saved") }

    var languageFilter by remember { mutableStateOf("All") }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectFileNode?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectFileNode?>(null) }
    var showAiAssistantSheet by remember { mutableStateOf(false) }
    var aiTaskPrompt by remember { mutableStateOf("Analyze this file for syntax/Gradle/Android errors, explain any issues, and provide corrected code.") }

    // Support jumping directly to a file & line from Build Error Management
    LaunchedEffect(editorJumpTarget, project?.files) {
        val target = editorJumpTarget
        if (project != null && target != null) {
            val match = project.files.firstOrNull { !it.isDirectory && it.relativePath.equals(target.first, ignoreCase = true) }
                ?: project.files.firstOrNull { !it.isDirectory && it.relativePath.endsWith(target.first, ignoreCase = true) }
            if (match != null) {
                selectedFile = match
                editorText = ProjectImporter.readFileText(project.rootDirPath, match.relativePath)
                lastSavedSnapshot = editorText
                highlightedLine = target.second
            }
            onClearJumpTarget()
        }
    }

    // Debounced Auto-Save
    LaunchedEffect(editorText, selectedFile?.relativePath, autoSaveEnabled) {
        val proj = project ?: return@LaunchedEffect
        val fileNode = selectedFile ?: return@LaunchedEffect
        if (!autoSaveEnabled || editorText == lastSavedSnapshot) return@LaunchedEffect
        saveStatusLabel = "Editing..."
        delay(850L)
        onSaveFile(proj, fileNode.relativePath, editorText, true)
        lastSavedSnapshot = editorText
        saveStatusLabel = "Auto-saved"
    }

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
            if (project == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No active project selected.", color = forge.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onBack) { Text("Return Home") }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 44.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("workspace_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = forge.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = forge.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${project.type.badge} • ${project.files.count { !it.isDirectory }} files • ${formatBytes(project.totalSizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = forge.textSecondary
                                )
                            }
                        }
                    }

                    // Auto-Save & Action Card
                    item {
                        ForgeCard {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyanBlueGradient)
                                    .clickable {
                                        if (project.type == ProjectType.WEB_HTML) {
                                            onWrapHtmlToApk(project)
                                        } else {
                                            onOpenBuildApk()
                                        }
                                    }
                                    .testTag("workspace_build_apk_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Build,
                                        contentDescription = null,
                                        tint = Color(0xFF06131E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (project.type == ProjectType.WEB_HTML) "Package HTML & Build APK" else "Build APK",
                                        color = Color(0xFF06131E),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (project.entryHtmlRelativePath != null) {
                                    Button(
                                        onClick = { onRunHtml(project) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ForgeEmeraldButton,
                                            contentColor = forge.textPrimary
                                        )
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Run Live", maxLines = 1, fontSize = 13.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onExportZip(project) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ForgeInputBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ForgeCyan)
                                ) {
                                    Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Export ZIP", maxLines = 1, fontSize = 13.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Auto Save", color = forge.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Saves edits to disk automatically", color = forge.textSecondary, fontSize = 11.5.sp)
                                }
                                Switch(
                                    checked = autoSaveEnabled,
                                    onCheckedChange = onToggleAutoSave,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF06131E),
                                        checkedTrackColor = ForgeCyan
                                    )
                                )
                            }
                        }
                    }

                    // Pre-flight Build Issues
                    if (scanIssues.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = ForgeAmberBadgeBg,
                                border = BorderStroke(1.dp, ForgeAmber.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = ForgeAmber)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Pre-flight Build Issues (${scanIssues.size})",
                                            color = ForgeAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    scanIssues.forEach { issue ->
                                        Text("• $issue", color = forge.textPrimary, fontSize = 12.5.sp)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { onSendIssuesToAi(scanIssues.joinToString("\n")) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ForgeAmber,
                                            contentColor = Color(0xFF1A1204)
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Fix with AI Engine", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Code Editor with Line Numbers & AI Code Assistant
                    if (selectedFile != null) {
                        item {
                            ForgeCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedFile!!.relativePath,
                                            color = ForgeCyan,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("${selectedFile!!.language} • $saveStatusLabel")
                                                if (highlightedLine != null) append(" • Line $highlightedLine")
                                            },
                                            color = if (highlightedLine != null) ForgeAmber else forge.textMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onClearCodeReview()
                                            showAiAssistantSheet = true
                                        },
                                        modifier = Modifier.size(44.dp).testTag("editor_ai_assist_button")
                                    ) {
                                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = "AI Code Assistant", tint = ForgeAmber)
                                    }
                                    IconButton(
                                        onClick = {
                                            onSaveFile(project, selectedFile!!.relativePath, editorText, false)
                                            lastSavedSnapshot = editorText
                                            saveStatusLabel = "Saved"
                                        },
                                        modifier = Modifier.size(44.dp).testTag("editor_save_button")
                                    ) {
                                        Icon(Icons.Outlined.Save, contentDescription = "Save File", tint = ForgeEmeraldAccent)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                val lineCount = editorText.count { it == '\n' } + 1
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(290.dp)
                                ) {
                                    // Line Numbers Gutter
                                    Column(
                                        modifier = Modifier
                                            .width(38.dp)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                                            .background(forge.cardElevated)
                                            .verticalScroll(rememberScrollState())
                                            .padding(vertical = 12.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        for (ln in 1..lineCount.coerceAtMost(400)) {
                                            Text(
                                                text = ln.toString(),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                lineHeight = 17.sp,
                                                color = if (highlightedLine == ln) ForgeAmber else forge.textMuted,
                                                fontWeight = if (highlightedLine == ln) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = editorText,
                                        onValueChange = { editorText = it },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .testTag("code_editor_input"),
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        ),
                                        shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = ForgeCyan,
                                            unfocusedBorderColor = ForgeInputBorder,
                                            focusedTextColor = forge.textPrimary,
                                            unfocusedTextColor = forge.textPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Project Files & Folder Management Toolbar
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Files & Folders (${project.files.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = forge.textPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { showNewFileDialog = true },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, ForgeInputBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("new_file_button")
                                    ) {
                                        Icon(Icons.Outlined.NoteAdd, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("New File", color = ForgeCyan, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { showNewFolderDialog = true },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, ForgeInputBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("new_folder_button")
                                    ) {
                                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Folder", color = ForgeEmeraldAccent, fontSize = 12.sp)
                                    }
                                }
                            }

                            val filters = listOf("All", "Kotlin", "Java", "XML", "Gradle", "Folder")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                filters.forEach { f ->
                                    FilterChip(
                                        selected = languageFilter == f,
                                        onClick = { languageFilter = f },
                                        label = { Text(f, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForgeBlueBadgeBg,
                                            selectedLabelColor = ForgeCyan
                                        )
                                    )
                                }
                            }
                        }
                    }

                    val filteredNodes = project.files.filter { node ->
                        when (languageFilter) {
                            "All" -> true
                            "Folder" -> node.isDirectory
                            else -> node.language.equals(languageFilter, ignoreCase = true)
                        }
                    }.take(160)

                    items(filteredNodes, key = { it.relativePath }) { node ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !node.isDirectory) {
                                    selectedFile = node
                                    highlightedLine = null
                                    editorText = ProjectImporter.readFileText(project.rootDirPath, node.relativePath)
                                    lastSavedSnapshot = editorText
                                    saveStatusLabel = "Saved"
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedFile?.relativePath == node.relativePath) ForgeTealBadgeBg else forge.cardSurface,
                            border = BorderStroke(1.dp, forge.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (node.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = when {
                                        node.isDirectory -> ForgeAmber
                                        node.language == "Kotlin" || node.language == "HTML" -> ForgeCyan
                                        node.language == "Java" || node.language == "Gradle" -> ForgeEmeraldAccent
                                        else -> forge.textSecondary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = node.relativePath,
                                        color = forge.textPrimary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (node.isDirectory) "Directory" else "${node.language} • ${formatBytes(node.sizeBytes)}",
                                        color = forge.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(onClick = { renameTarget = node }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename", tint = forge.textSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { deleteTarget = node }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = forge.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFileDialog && project != null) {
        var newFilePath by remember { mutableStateOf("app/src/main/java/Helper.kt") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("Create New File", color = forge.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter relative file path (.kt, .java, .xml, .gradle.kts, .html):", color = forge.textSecondary, fontSize = 12.5.sp)
                    OutlinedTextField(
                        value = newFilePath,
                        onValueChange = { newFilePath = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_file_path_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForgeCyan,
                            unfocusedBorderColor = ForgeInputBorder,
                            focusedTextColor = forge.textPrimary,
                            unfocusedTextColor = forge.textPrimary
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val starter = when {
                        newFilePath.endsWith(".kt", true) -> "// Created in DroidForge\n\nclass NewClass {\n}\n"
                        newFilePath.endsWith(".java", true) -> "// Created in DroidForge\n\npublic class NewClass {\n}\n"
                        newFilePath.endsWith(".xml", true) -> "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n</resources>\n"
                        else -> ""
                    }
                    showNewFileDialog = false
                    onCreateFile(project, newFilePath, starter)
                }) {
                    Text("Create", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel", color = forge.textSecondary) }
            }
        )
    }

    if (showNewFolderDialog && project != null) {
        var newFolderPath by remember { mutableStateOf("app/src/main/res/raw") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = forge.cardSurface,
            title = { Text("Create Folder", color = forge.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newFolderPath,
                    onValueChange = { newFolderPath = it },
                    label = { Text("Folder Path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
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
                    showNewFolderDialog = false
                    onCreateFolder(project, newFolderPath)
                }) {
                    Text("Create", color = ForgeEmeraldAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel", color = forge.textSecondary) }
            }
        )
    }

    if (renameTarget != null && project != null) {
        val target = renameTarget!!
        var newName by remember(target.relativePath) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = forge.cardSurface,
            title = { Text("Rename '${target.name}'", color = forge.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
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
                    renameTarget = null
                    onRenameEntry(project, target.relativePath, newName)
                }) {
                    Text("Rename", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = forge.textSecondary) }
            }
        )
    }

    if (deleteTarget != null && project != null) {
        val target = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = forge.cardSurface,
            title = { Text("Delete '${target.name}'?", color = forge.textPrimary) },
            text = { Text("This permanently deletes '${target.relativePath}' from the project.", color = forge.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    if (selectedFile?.relativePath == target.relativePath) selectedFile = null
                    deleteTarget = null
                    onDeleteEntry(project, target.relativePath)
                }) {
                    Text("Delete", color = ForgeError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = forge.textSecondary) }
            }
        )
    }

    if (showAiAssistantSheet && project != null && selectedFile != null) {
        ModalBottomSheet(
            onDismissRequest = { showAiAssistantSheet = false },
            containerColor = forge.background,
            contentColor = forge.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("AI Code Assistant (${selectedEngine.label})", style = MaterialTheme.typography.titleLarge, color = forge.textPrimary)
                Text("File: ${selectedFile!!.relativePath}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = ForgeCyan)

                OutlinedTextField(
                    value = aiTaskPrompt,
                    onValueChange = { aiTaskPrompt = it },
                    label = { Text("Instruction") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForgeCyan,
                        unfocusedBorderColor = ForgeInputBorder,
                        focusedTextColor = forge.textPrimary,
                        unfocusedTextColor = forge.textPrimary
                    )
                )

                Button(
                    onClick = { onAnalyzeCodeFile(selectedFile!!.relativePath, editorText, aiTaskPrompt) },
                    enabled = !isAiReviewingCode,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = Color(0xFF06131E))
                ) {
                    if (isAiReviewingCode) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF06131E))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analyze & Suggest Fix", fontWeight = FontWeight.Bold)
                    }
                }

                if (aiCodeReview != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = forge.cardSurface,
                        border = BorderStroke(1.dp, forge.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(aiCodeReview.summary, color = forge.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (aiCodeReview.issues.isNotEmpty()) {
                                aiCodeReview.issues.forEach { issue ->
                                    Text("• $issue", color = ForgeAmber, fontSize = 12.5.sp)
                                }
                            }
                            Text(aiCodeReview.explanation, color = forge.textSecondary, fontSize = 13.sp)
                            if (!aiCodeReview.correctedCode.isNullOrBlank()) {
                                Button(
                                    onClick = {
                                        editorText = aiCodeReview.correctedCode
                                        onSaveFile(project, selectedFile!!.relativePath, aiCodeReview.correctedCode, false)
                                        lastSavedSnapshot = aiCodeReview.correctedCode
                                        showAiAssistantSheet = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForgeEmeraldButton, contentColor = forge.textPrimary)
                                ) {
                                    Text("Apply Corrected Code & Save", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format("%.2f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}
