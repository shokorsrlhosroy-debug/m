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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WebsiteApkConfig
import com.example.domain.WebsiteProbeResult
import com.example.ui.theme.CyanBlueGradient
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.ForgeTealBadgeBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalForgeColors

@Composable
fun WebsiteToApkScreen(
    probeResult: WebsiteProbeResult?,
    isProbingUrl: Boolean,
    onProbeUrl: (String) -> Unit,
    onPreviewUrl: (String) -> Unit,
    onGenerateProject: (WebsiteApkConfig) -> Unit,
    onBack: () -> Unit
) {
    val forge = LocalForgeColors.current
    var urlInput by remember { mutableStateOf("https://") }
    var appName by remember { mutableStateOf("My Web App") }
    var packageName by remember { mutableStateOf("com.droidforge.webapp") }
    var enableJs by remember { mutableStateOf(true) }
    var enableDom by remember { mutableStateOf(true) }
    var offlineFallback by remember { mutableStateOf(true) }

    LaunchedEffect(probeResult) {
        if (probeResult != null) {
            urlInput = probeResult.finalUrl
            if (!probeResult.pageTitle.isNullOrBlank()) {
                appName = probeResult.pageTitle.take(28)
                val slug = appName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "webapp" }
                packageName = "com.droidforge.$slug"
            }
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
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 44.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                                .testTag("website_apk_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = forge.textPrimary)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Website to APK", style = MaterialTheme.typography.titleLarge, color = forge.textPrimary)
                            Text("Generate a real Android Gradle WebView project", style = MaterialTheme.typography.bodySmall, color = forge.textSecondary)
                        }
                    }
                }

                item {
                    ForgeCard {
                        Text("Website URL", style = MaterialTheme.typography.labelLarge, color = forge.textPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("website_url_input"),
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Outlined.Language, contentDescription = null, tint = ForgeCyan) },
                            placeholder = { Text("https://example.com") },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ForgeCyan,
                                unfocusedBorderColor = ForgeInputBorder,
                                focusedTextColor = forge.textPrimary,
                                unfocusedTextColor = forge.textPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onProbeUrl(urlInput) },
                                enabled = urlInput.length > 4 && !isProbingUrl,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ForgeInputBorder)
                            ) {
                                if (isProbingUrl) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ForgeCyan)
                                } else {
                                    Text("Verify URL", color = ForgeCyan, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            OutlinedButton(
                                onClick = { onPreviewUrl(urlInput) },
                                enabled = urlInput.length > 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ForgeInputBorder)
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Live Preview", color = ForgeEmeraldAccent, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (probeResult != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ForgeTealBadgeBg
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "HTTP ${probeResult.statusCode} • ${probeResult.pageTitle ?: probeResult.finalUrl}",
                                        color = ForgeEmeraldAccent,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = appName,
                            onValueChange = { appName = it },
                            label = { Text("App Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ForgeCyan,
                                unfocusedBorderColor = ForgeInputBorder,
                                focusedTextColor = forge.textPrimary,
                                unfocusedTextColor = forge.textPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = packageName,
                            onValueChange = { packageName = it },
                            label = { Text("Android Package ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ForgeCyan,
                                unfocusedBorderColor = ForgeInputBorder,
                                focusedTextColor = forge.textPrimary,
                                unfocusedTextColor = forge.textPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        ToggleRow("Enable JavaScript", enableJs) { enableJs = it }
                        ToggleRow("Enable DOM Storage", enableDom) { enableDom = it }
                        ToggleRow("Offline Retry Screen", offlineFallback) { offlineFallback = it }

                        Spacer(modifier = Modifier.height(16.dp))

                        val canGenerate = urlInput.trim().length > 8 && appName.isNotBlank()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (canGenerate) CyanBlueGradient else androidx.compose.ui.graphics.SolidColor(forge.cardElevated)
                                )
                                .clickable(enabled = canGenerate) {
                                    onGenerateProject(
                                        WebsiteApkConfig(
                                            url = urlInput,
                                            appName = appName,
                                            packageName = packageName,
                                            enableJavaScript = enableJs,
                                            enableDomStorage = enableDom,
                                            offlineFallback = offlineFallback
                                        )
                                    )
                                }
                                .testTag("generate_website_apk_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Build,
                                    contentDescription = null,
                                    tint = if (canGenerate) Color(0xFF06131E) else forge.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Generate Android Project & Build",
                                    color = if (canGenerate) Color(0xFF06131E) else forge.textMuted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val forge = LocalForgeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = forge.textPrimary, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF06131E),
                checkedTrackColor = ForgeCyan
            )
        )
    }
}
