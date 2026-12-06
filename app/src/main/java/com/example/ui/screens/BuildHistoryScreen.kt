package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.model.BuildHistoryRecord
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeAmberBadgeBg
import com.example.ui.theme.ForgeBlueBadgeBg
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeEmeraldButton
import com.example.ui.theme.ForgeError
import com.example.ui.theme.ForgeErrorBg
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.ForgeTealBadgeBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalForgeColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BuildHistoryScreen(
    records: List<BuildHistoryRecord>,
    onExportApk: (File) -> Unit,
    onRenameApk: (BuildHistoryRecord, String) -> Unit,
    onInspectApk: (File) -> Unit,
    onAnalyzeFailureWithAi: (String) -> Unit,
    onDeleteRecord: (BuildHistoryRecord) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val forge = LocalForgeColors.current
    val context = LocalContext.current
    var filter by remember { mutableStateOf("All") }
    var activeLogRecord by remember { mutableStateOf<BuildHistoryRecord?>(null) }
    var renameRecord by remember { mutableStateOf<BuildHistoryRecord?>(null) }

    val filtered = records.filter { rec ->
        when (filter) {
            "Success" -> rec.status == "SUCCESS"
            "Failed" -> rec.status == "FAILED"
            "APKs" -> rec.apkFilePath != null && File(rec.apkFilePath).exists()
            else -> true
        }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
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
                                .testTag("build_history_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = forge.textPrimary)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Build History & APKs", style = MaterialTheme.typography.titleLarge, color = forge.textPrimary)
                            Text("${records.size} saved build record(s) & compiled APKs", style = MaterialTheme.typography.bodySmall, color = forge.textSecondary)
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Success", "Failed", "APKs").forEach { tab ->
                            FilterChip(
                                selected = filter == tab,
                                onClick = { filter = tab },
                                label = { Text(tab, fontSize = 12.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForgeBlueBadgeBg,
                                    selectedLabelColor = ForgeCyan
                                )
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        ForgeCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("No build records yet", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Run a Local Build or Cloud Build to save build logs, error diagnostics, and compiled APK artifacts here.",
                                    color = forge.textSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { rec ->
                        val isSuccess = rec.status == "SUCCESS"
                        val apkFile = rec.apkFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                        val dateText = remember(rec.timestampMillis) {
                            SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(rec.timestampMillis))
                        }

                        ForgeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (isSuccess) ForgeEmeraldAccent else ForgeError,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = rec.projectName,
                                            color = forge.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${rec.packageName} • v${rec.versionName} (${rec.versionCode})",
                                            fontFamily = JetBrainsMonoFamily,
                                            color = ForgeCyan,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteRecord(rec) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Record", tint = forge.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(rec.buildMode.label, ForgeBlueBadgeBg, ForgeCyan)
                                StatusPill(rec.buildVariant.label, ForgeAmberBadgeBg, ForgeAmber)
                                StatusPill(
                                    if (isSuccess) "SUCCESS" else "FAILED",
                                    if (isSuccess) ForgeTealBadgeBg else ForgeErrorBg,
                                    if (isSuccess) ForgeEmeraldAccent else ForgeError
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "$dateText • ${(rec.durationMs / 1000.0).let { String.format("%.1fs", it) }}" +
                                    if (apkFile != null) " • ${apkFile.name} (${formatBytes(apkFile.length())})" else "",
                                color = forge.textSecondary,
                                fontSize = 12.sp
                            )

                            if (!rec.errorSummary.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                val loc = if (rec.primaryErrorFile != null) {
                                    " (${rec.primaryErrorFile}${rec.primaryErrorLine?.let { ":$it" } ?: ""})"
                                } else ""
                                Text(
                                    text = "${rec.errorSummary}$loc",
                                    color = ForgeError,
                                    fontSize = 12.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { activeLogRecord = rec },
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ForgeInputBorder),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.Terminal, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Build Log", color = ForgeCyan, fontSize = 12.sp)
                                }

                                if (!isSuccess) {
                                    Button(
                                        onClick = { onAnalyzeFailureWithAi(rec.logText.ifBlank { rec.errorSummary.orEmpty() }) },
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ForgeErrorBg, contentColor = ForgeError),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("AI Diagnose", fontSize = 12.sp)
                                    }
                                } else if (apkFile != null) {
                                    Button(
                                        onClick = { onInspectApk(apkFile) },
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ForgeEmeraldButton, contentColor = forge.textPrimary),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(Icons.Outlined.Android, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Inspect", fontSize = 12.sp)
                                    }
                                }
                            }

                            if (apkFile != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onExportApk(apkFile) },
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ForgeInputBorder),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Icon(Icons.Outlined.Download, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Download", color = forge.textPrimary, fontSize = 11.5.sp, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    apkFile
                                                )
                                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/vnd.android.package-archive")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(Intent.createChooser(viewIntent, "Install / Open APK"))
                                            }.onFailure {
                                                onShowMessage("Use Download to save APK, then open it from Files to install.")
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ForgeInputBorder),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Icon(Icons.Outlined.InstallMobile, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Install", color = forge.textPrimary, fontSize = 11.5.sp, maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = { renameRecord = rec },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename APK", tint = ForgeAmber, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    apkFile
                                                )
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/vnd.android.package-archive"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(share, "Share APK"))
                                            }
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share APK", tint = ForgeCyan, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (activeLogRecord != null) {
        val rec = activeLogRecord!!
        AlertDialog(
            onDismissRequest = { activeLogRecord = null },
            containerColor = forge.cardSurface,
            title = { Text("Saved Build Log • ${rec.projectName}", color = forge.textPrimary) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(forge.background)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    Text(
                        text = rec.logText.ifBlank { "No log output captured." },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = forge.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activeLogRecord = null }) {
                    Text("Close", color = ForgeCyan)
                }
            }
        )
    }

    if (renameRecord != null) {
        val rec = renameRecord!!
        var newName by remember(rec.id) { mutableStateOf(rec.apkFileName?.removeSuffix(".apk") ?: rec.projectName) }
        AlertDialog(
            onDismissRequest = { renameRecord = null },
            containerColor = forge.cardSurface,
            title = { Text("Rename APK File", color = forge.textPrimary) },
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
                    renameRecord = null
                    onRenameApk(rec, newName)
                }) {
                    Text("Rename", color = ForgeCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameRecord = null }) {
                    Text("Cancel", color = forge.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatusPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text = text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
