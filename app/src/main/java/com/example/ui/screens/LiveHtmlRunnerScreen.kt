package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ConsoleLogEntry
import com.example.data.model.ImportedProject
import com.example.domain.ProjectImporter
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeEmeraldButton
import com.example.ui.theme.ForgeError
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalForgeColors
import java.io.File

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveHtmlRunnerScreen(
    project: ImportedProject?,
    urlOverride: String?,
    consoleLogs: List<ConsoleLogEntry>,
    onImportHtmlClick: () -> Unit,
    onSaveHtmlCode: (ImportedProject, String, String) -> Unit,
    onPackageAsApk: (ImportedProject) -> Unit,
    onAppendLog: (String, String, String) -> Unit,
    onClearLogs: () -> Unit,
    onFixErrorWithAi: (String, String?) -> Unit,
    onBack: () -> Unit
) {
    val forge = LocalForgeColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Sandbox, 1 = Code, 2 = Console
    var reloadKey by remember { mutableIntStateOf(0) }

    val entryRel = project?.entryHtmlRelativePath ?: "index.html"
    var editableHtml by remember(project?.id, entryRel) {
        mutableStateOf(
            if (project != null && project.entryHtmlRelativePath != null) {
                ProjectImporter.readFileText(project.rootDirPath, entryRel)
            } else {
                DEFAULT_STARTER_HTML
            }
        )
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Scaffold(
        containerColor = forge.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(forge.background)
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp, start = 10.dp, end = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("html_runner_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = forge.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live HTML Runner",
                        style = MaterialTheme.typography.titleLarge,
                        color = forge.textPrimary
                    )
                    Text(
                        text = urlOverride ?: project?.name ?: "Interactive Sandbox",
                        style = MaterialTheme.typography.bodySmall,
                        color = forge.textSecondary
                    )
                }
                IconButton(
                    onClick = onImportHtmlClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = "Import HTML",
                        tint = ForgeCyan
                    )
                }
                IconButton(
                    onClick = {
                        reloadKey++
                        webViewRef?.reload()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reload",
                        tint = forge.textPrimary
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = forge.cardSurface,
                contentColor = ForgeCyan
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Phone Frame") },
                    icon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("HTML Code") },
                    icon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Console (${consoleLogs.size})") },
                    icon = { Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            when (selectedTab) {
                0 -> {
                    // Interactive Phone Sandbox Frame
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp))
                                .border(2.dp, forge.cardBorder, RoundedCornerShape(24.dp))
                                .background(Color.White)
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.allowFileAccess = true
                                        settings.allowContentAccess = true
                                        settings.loadWithOverviewMode = true
                                        settings.useWideViewPort = true
                                        webViewClient = object : WebViewClient() {
                                            override fun onReceivedError(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                                error: WebResourceError?
                                            ) {
                                                onAppendLog(
                                                    "ERROR",
                                                    "WebView load error: ${error?.description}",
                                                    request?.url?.toString() ?: "sandbox"
                                                )
                                            }
                                        }
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                                                onAppendLog(
                                                    msg.messageLevel().name,
                                                    msg.message(),
                                                    "${msg.sourceId().substringAfterLast('/')}:${msg.lineNumber()}"
                                                )
                                                return true
                                            }
                                        }
                                        webViewRef = this
                                    }
                                },
                                update = { webView ->
                                    val tagKey = "$reloadKey|${urlOverride ?: ""}|${project?.id ?: "starter"}|${editableHtml.hashCode()}"
                                    if (webView.tag != tagKey) {
                                        webView.tag = tagKey
                                        when {
                                            !urlOverride.isNullOrBlank() -> webView.loadUrl(urlOverride)
                                            project != null && project.entryHtmlRelativePath != null -> {
                                                val baseDir = File(project.rootDirPath, entryRel).parentFile
                                                val baseUrl = if (baseDir != null) "file://${baseDir.absolutePath}/" else "file://${project.rootDirPath}/"
                                                webView.loadDataWithBaseURL(baseUrl, editableHtml, "text/html", "utf-8", null)
                                            }
                                            else -> {
                                                webView.loadDataWithBaseURL("https://droidforge.local/", editableHtml, "text/html", "utf-8", null)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    if (project != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPackageAsApk(project) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("package_html_apk_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForgeEmeraldButton,
                                    contentColor = forge.textPrimary
                                )
                            ) {
                                Icon(Icons.Outlined.Build, contentDescription = null, tint = ForgeEmeraldAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Convert HTML Project to Android APK", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = editableHtml,
                            onValueChange = { editableHtml = it },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ForgeCyan,
                                unfocusedBorderColor = ForgeInputBorder,
                                focusedTextColor = forge.textPrimary,
                                unfocusedTextColor = forge.textPrimary
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (project != null && project.entryHtmlRelativePath != null) {
                                        onSaveHtmlCode(project, entryRel, editableHtml)
                                    }
                                    reloadKey++
                                    selectedTab = 0
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                border = BorderStroke(1.dp, ForgeCyan),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ForgeCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save & Run", color = ForgeCyan, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("WebView Console Output", color = forge.textPrimary, fontWeight = FontWeight.SemiBold)
                            Row {
                                val errors = consoleLogs.filter { it.level.equals("ERROR", true) }
                                if (errors.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            val errText = errors.joinToString("\n") { "${it.source}: ${it.message}" }
                                            onFixErrorWithAi(errText, project?.entryHtmlRelativePath)
                                        },
                                        border = BorderStroke(1.dp, ForgeAmber),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("AI Fix", color = ForgeAmber, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                IconButton(onClick = onClearLogs) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear Logs", tint = forge.textSecondary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (consoleLogs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(forge.cardSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No console output yet. Interact with the page to see logs.", color = forge.textSecondary, fontSize = 13.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(forge.cardSurface)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(consoleLogs, key = { it.id }) { log ->
                                    val color = when {
                                        log.level.contains("ERROR", true) -> ForgeError
                                        log.level.contains("WARN", true) -> ForgeAmber
                                        else -> ForgeEmeraldAccent
                                    }
                                    Surface(
                                        color = forge.cardElevated,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "[${log.level}] ${log.source}",
                                                color = color,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = log.message,
                                                color = forge.textPrimary,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp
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
}

private val DEFAULT_STARTER_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>DroidForge Sandbox</title>
  <style>
    body { margin:0; font-family: system-ui, sans-serif; background:#0B111C; color:#F1F5F9; display:flex; align-items:center; justify-content:center; min-height:100vh; }
    .card { background:#131B29; border:1px solid #1F2B3E; border-radius:20px; padding:28px; width:82%; max-width:340px; text-align:center; }
    h2 { margin:0 0 8px; color:#38BDF8; }
    p { color:#8E9BAE; font-size:14px; line-height:1.5; }
    button { margin-top:16px; width:100%; padding:14px; border:none; border-radius:12px; background:linear-gradient(90deg,#38BDF8,#2563EB); color:#06131E; font-weight:700; font-size:15px; cursor:pointer; }
  </style>
</head>
<body>
  <div class="card">
    <h2>DroidForge Web Sandbox</h2>
    <p>Import an .html file or edit the HTML Code tab to test real clicks &amp; console output.</p>
    <button onclick="console.log('Sandbox button clicked at ' + new Date().toLocaleTimeString()); this.innerText='Verified Click!';">Test Interactive Click</button>
  </div>
</body>
</html>
""".trimIndent()
