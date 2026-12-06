package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ApkAnalysisResult
import com.example.ui.theme.CyanBlueGradient
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeBlueBadgeBg
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeEmeraldButton
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.ForgeTealBadgeBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalForgeColors

@Composable
fun ApkAnalyzerScreen(
    analysis: ApkAnalysisResult?,
    onPickApkClick: () -> Unit,
    onSaveIconClick: () -> Unit,
    onExtractEntryClick: (String) -> Unit,
    onExtractWebAppClick: () -> Unit,
    onBack: () -> Unit
) {
    val forge = LocalForgeColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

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
                    .widthIn(max = 660.dp)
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
                                .testTag("apk_analyzer_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = forge.textPrimary)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("APK Analyzer", style = MaterialTheme.typography.titleLarge, color = forge.textPrimary)
                            Text("Manifest, permissions, DEX, ABIs & asset extractor", style = MaterialTheme.typography.bodySmall, color = forge.textSecondary)
                        }
                        IconButton(onClick = onPickApkClick, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = "Pick APK", tint = ForgeCyan)
                        }
                    }
                }

                if (analysis == null) {
                    item {
                        ForgeCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(ForgeTealBadgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Android, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(34.dp))
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text("Inspect Any .APK Binary", style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Select an APK file to extract its app icon, package ID, SDK versions, declared permissions, DEX count, native ABIs, and embedded files.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = forge.textSecondary
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = onPickApkClick,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("pick_apk_inside_analyzer"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = Color(0xFF06131E))
                                ) {
                                    Text("Select .APK File", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    // Summary Card with Icon + Metadata
                    item {
                        ForgeCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ForgeBlueBadgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (analysis.iconBitmap != null) {
                                        Image(
                                            bitmap = analysis.iconBitmap.asImageBitmap(),
                                            contentDescription = "App Icon",
                                            modifier = Modifier.size(48.dp)
                                        )
                                    } else {
                                        Icon(Icons.Outlined.Android, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(32.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(analysis.appName, style = MaterialTheme.typography.titleMedium, color = forge.textPrimary)
                                    Text(analysis.packageName, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = ForgeCyan)
                                    Text(
                                        text = "v${analysis.versionName} (${analysis.versionCode}) • ${formatBytes(analysis.fileSizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = forge.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricTile(Modifier.weight(1f), "minSdk", analysis.minSdk?.toString() ?: "?")
                                MetricTile(Modifier.weight(1f), "targetSdk", analysis.targetSdk?.toString() ?: "?")
                                MetricTile(Modifier.weight(1f), "DEX", analysis.dexCount.toString())
                                MetricTile(Modifier.weight(1f), "Files", analysis.totalEntries.toString())
                            }

                            if (analysis.nativeAbis.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Native ABIs: ${analysis.nativeAbis.joinToString(", ")}",
                                    color = forge.textSecondary,
                                    fontSize = 12.5.sp
                                )
                            }
                            if (analysis.signatureEntries.isNotEmpty()) {
                                Text(
                                    text = "Signing: ${analysis.signatureEntries.joinToString(", ")}",
                                    color = ForgeEmeraldAccent,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (analysis.iconBitmap != null) {
                                    OutlinedButton(
                                        onClick = onSaveIconClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ForgeInputBorder)
                                    ) {
                                        Icon(Icons.Outlined.Image, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save Icon", color = ForgeCyan, fontSize = 13.sp)
                                    }
                                }
                                if (analysis.webAssetPaths.isNotEmpty()) {
                                    Button(
                                        onClick = onExtractWebAppClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ForgeEmeraldButton, contentColor = forge.textPrimary)
                                    ) {
                                        Icon(Icons.Outlined.Language, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Run Web Assets", fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = forge.cardSurface,
                            contentColor = ForgeCyan,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp))
                        ) {
                            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Permissions (${analysis.permissions.size})") })
                            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Components") })
                            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Files") })
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            if (analysis.permissions.isEmpty()) {
                                item {
                                    ForgeCard { Text("No permissions declared in AndroidManifest.xml.", color = forge.textSecondary) }
                                }
                            } else {
                                items(analysis.permissions) { perm ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = forge.cardSurface,
                                        border = BorderStroke(1.dp, forge.cardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.Security, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(perm, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = forge.textPrimary)
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            item {
                                ForgeCard {
                                    Text("Activities (${analysis.activities.size})", color = ForgeCyan, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    analysis.activities.take(30).forEach { act ->
                                        Text("• $act", fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, color = forge.textPrimary)
                                    }
                                    if (analysis.services.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("Services (${analysis.services.size})", color = ForgeEmeraldAccent, fontWeight = FontWeight.SemiBold)
                                        analysis.services.forEach { svc ->
                                            Text("• $svc", fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, color = forge.textPrimary)
                                        }
                                    }
                                    if (analysis.receivers.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("Receivers (${analysis.receivers.size})", color = ForgeAmber, fontWeight = FontWeight.SemiBold)
                                        analysis.receivers.forEach { rcv ->
                                            Text("• $rcv", fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, color = forge.textPrimary)
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            items(analysis.allEntries.take(150), key = { it.path }) { entry ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = forge.cardSurface,
                                    border = BorderStroke(1.dp, forge.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.path,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                color = forge.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatBytes(entry.uncompressedSize),
                                                fontSize = 11.sp,
                                                color = forge.textMuted
                                            )
                                        }
                                        IconButton(
                                            onClick = { onExtractEntryClick(entry.path) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.Download, contentDescription = "Extract File", tint = ForgeCyan, modifier = Modifier.size(18.dp))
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
}

@Composable
private fun MetricTile(modifier: Modifier = Modifier, label: String, value: String) {
    val forge = LocalForgeColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(forge.cardElevated)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = forge.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(label, color = forge.textMuted, fontSize = 11.sp)
    }
}
