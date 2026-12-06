package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiEngine
import com.example.data.model.ApiProvider
import com.example.data.model.ConnectionStatus
import com.example.data.model.ProviderUiState
import com.example.ui.components.AiBotBadgeIcon
import com.example.ui.components.GeminiBrandIcon
import com.example.ui.components.GitHubBrandIcon
import com.example.ui.components.GroqBrandIcon
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeButtonDisabledBg
import com.example.ui.theme.ForgeButtonDisabledText
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent
import com.example.ui.theme.ForgeEmeraldFill
import com.example.ui.theme.ForgeError
import com.example.ui.theme.ForgeErrorBg
import com.example.ui.theme.ForgeInputBorder
import com.example.ui.theme.ForgeTealBadgeBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalForgeColors

@Composable
fun ApiSettingsScreen(
    focusProvider: ApiProvider,
    githubState: ProviderUiState,
    geminiState: ProviderUiState,
    groqState: ProviderUiState,
    selectedEngine: AiEngine,
    onSelectEngine: (AiEngine) -> Unit,
    onInputChanged: (ApiProvider, String) -> Unit,
    onConnect: (ApiProvider) -> Unit,
    onSave: (ApiProvider) -> Unit,
    onDisconnect: (ApiProvider, Boolean) -> Unit,
    onClose: () -> Unit
) {
    val forge = LocalForgeColors.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var showGithubToken by remember { mutableStateOf(false) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showGroqKey by remember { mutableStateOf(false) }

    LaunchedEffect(focusProvider) {
        when (focusProvider) {
            ApiProvider.GEMINI -> {
                onSelectEngine(AiEngine.GEMINI)
                listState.animateScrollToItem(2)
            }
            ApiProvider.GROQ -> {
                onSelectEngine(AiEngine.GROQ)
                listState.animateScrollToItem(2)
            }
            ApiProvider.GITHUB -> {
                listState.animateScrollToItem(1)
            }
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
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
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 44.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header matching exact ZipForge API Settings screenshot
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "API Settings",
                                style = MaterialTheme.typography.headlineMedium,
                                color = forge.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("close_api_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close API Settings",
                                    tint = forge.textPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Set your keys once, before importing anything. Every key is stored encrypted on this device with Android KeyStore.",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, lineHeight = 20.sp),
                            color = forge.textSecondary
                        )
                    }
                }

                // Card 1: GitHub (matches ZipForge screenshot)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = forge.cardSurface,
                        border = BorderStroke(1.dp, forge.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            // Icon + Heading
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(ForgeTealBadgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GitHubBrandIcon(size = 20.dp, tint = ForgeEmeraldAccent)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "GitHub",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = forge.textPrimary,
                                        fontSize = 17.sp
                                    )
                                    Text(
                                        text = "Where your projects are built",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = forge.textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                                ConnectionBadgePill(githubState.status)
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Token Input Field with Key + Eye icon
                            ApiKeyOutlinedField(
                                value = githubState.inputKey,
                                onValueChange = { onInputChanged(ApiProvider.GITHUB, it) },
                                placeholder = "GitHub Personal Access Token",
                                showPlainText = showGithubToken,
                                onToggleVisibility = { showGithubToken = !showGithubToken },
                                testTagInput = "github_token_input",
                                testTagEye = "github_eye_toggle"
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Stored encrypted on this device with Android KeyStore. Needs 'repo' and 'workflow' scopes.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                                color = forge.textSecondary
                            )

                            ConnectionDetailsBanner(status = githubState.status)

                            Spacer(modifier = Modifier.height(16.dp))

                            // Primary Action Row matching screenshot: [Get API Key] [Connect]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { openExternalUrl(ApiProvider.GITHUB.docsUrl) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("github_get_key_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ForgeInputBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ForgeCyan),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        tint = ForgeCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Get API Key",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val canConnect = githubState.inputKey.isNotBlank() && !githubState.isBusy
                                Button(
                                    onClick = { onConnect(ApiProvider.GITHUB) },
                                    enabled = canConnect,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("github_connect_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ForgeCyan,
                                        contentColor = Color(0xFF06131E),
                                        disabledContainerColor = ForgeButtonDisabledBg,
                                        disabledContentColor = ForgeButtonDisabledText
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    if (githubState.isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = ForgeCyan
                                        )
                                    } else {
                                        Text(
                                            text = "Connect",
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Save + Disconnect / Delete Key row
                            Spacer(modifier = Modifier.height(10.dp))
                            SecondaryKeyActionsRow(
                                canSave = githubState.inputKey.isNotBlank() && !githubState.isBusy,
                                canDisconnect = githubState.hasSavedKey || githubState.status is ConnectionStatus.Connected,
                                saveTestTag = "github_save_button",
                                disconnectTestTag = "github_disconnect_button",
                                deleteTestTag = "github_delete_button",
                                onSave = { onSave(ApiProvider.GITHUB) },
                                onDisconnect = { onDisconnect(ApiProvider.GITHUB, false) },
                                onDeleteKey = { onDisconnect(ApiProvider.GITHUB, true) }
                            )
                        }
                    }
                }

                // Card 2: AI Engine — Build Error Fixer (matches ZipForge screenshot)
                item {
                    val activeProvider = if (selectedEngine == AiEngine.GEMINI) ApiProvider.GEMINI else ApiProvider.GROQ
                    val activeState = if (selectedEngine == AiEngine.GEMINI) geminiState else groqState
                    val showActivePlain = if (selectedEngine == AiEngine.GEMINI) showGeminiKey else showGroqKey

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = forge.cardSurface,
                        border = BorderStroke(1.dp, forge.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            // Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(ForgeTealBadgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AiBotBadgeIcon(size = 20.dp, tint = ForgeEmeraldAccent)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AI Engine — Build Error Fixer",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = forge.textPrimary,
                                        fontSize = 17.sp
                                    )
                                    Text(
                                        text = "Powers automatic build-error repair",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = forge.textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Engine Selector Pills matching screenshot: [ Gemini ] [ Groq (free) ]
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EnginePillButton(
                                    selected = selectedEngine == AiEngine.GEMINI,
                                    label = "Gemini",
                                    icon = { GeminiBrandIcon(size = 16.dp, tint = if (selectedEngine == AiEngine.GEMINI) Color.White else ForgeCyan) },
                                    testTag = "engine_pill_gemini",
                                    onClick = { onSelectEngine(AiEngine.GEMINI) }
                                )
                                EnginePillButton(
                                    selected = selectedEngine == AiEngine.GROQ,
                                    label = "Groq (free)",
                                    icon = { GroqBrandIcon(size = 16.dp) },
                                    testTag = "engine_pill_groq",
                                    onClick = { onSelectEngine(AiEngine.GROQ) }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "The selected engine powers Fix with AI (automatic build-error repair). Switch any time — each engine uses its own saved key.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                                color = forge.textSecondary
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Active Engine Sub-header with Provider Icon & Status Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (selectedEngine == AiEngine.GEMINI) {
                                        GeminiBrandIcon(size = 18.dp, tint = ForgeCyan)
                                    } else {
                                        GroqBrandIcon(size = 18.dp)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedEngine == AiEngine.GEMINI) "Gemini API Configuration" else "Groq API Configuration",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = forge.textPrimary
                                    )
                                }
                                ConnectionBadgePill(activeState.status)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            ApiKeyOutlinedField(
                                value = activeState.inputKey,
                                onValueChange = { onInputChanged(activeProvider, it) },
                                placeholder = if (selectedEngine == AiEngine.GEMINI) "Your Gemini API Key" else "Your Groq API Key",
                                showPlainText = showActivePlain,
                                onToggleVisibility = {
                                    if (selectedEngine == AiEngine.GEMINI) {
                                        showGeminiKey = !showGeminiKey
                                    } else {
                                        showGroqKey = !showGroqKey
                                    }
                                },
                                testTagInput = if (selectedEngine == AiEngine.GEMINI) "gemini_key_input" else "groq_key_input",
                                testTagEye = if (selectedEngine == AiEngine.GEMINI) "gemini_eye_toggle" else "groq_eye_toggle"
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = if (selectedEngine == AiEngine.GEMINI) {
                                    "Each user brings their own free key from Google AI Studio. Encrypted on device with Android KeyStore and never sent anywhere except Gemini API."
                                } else {
                                    "Create a free API key at Groq Console. Encrypted on device with Android KeyStore and sent only to Groq API."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                                color = forge.textSecondary
                            )

                            ConnectionDetailsBanner(status = activeState.status)

                            Spacer(modifier = Modifier.height(16.dp))

                            // Primary Action Row: [Get API Key] [Connect]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { openExternalUrl(activeProvider.docsUrl) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag(if (selectedEngine == AiEngine.GEMINI) "gemini_get_key_button" else "groq_get_key_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ForgeInputBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ForgeCyan),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        tint = ForgeCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Get API Key",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val canConnect = activeState.inputKey.isNotBlank() && !activeState.isBusy
                                Button(
                                    onClick = { onConnect(activeProvider) },
                                    enabled = canConnect,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag(if (selectedEngine == AiEngine.GEMINI) "gemini_connect_button" else "groq_connect_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ForgeCyan,
                                        contentColor = Color(0xFF06131E),
                                        disabledContainerColor = ForgeButtonDisabledBg,
                                        disabledContentColor = ForgeButtonDisabledText
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    if (activeState.isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = ForgeCyan
                                        )
                                    } else {
                                        Text(
                                            text = "Connect",
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            SecondaryKeyActionsRow(
                                canSave = activeState.inputKey.isNotBlank() && !activeState.isBusy,
                                canDisconnect = activeState.hasSavedKey || activeState.status is ConnectionStatus.Connected,
                                saveTestTag = if (selectedEngine == AiEngine.GEMINI) "gemini_save_button" else "groq_save_button",
                                disconnectTestTag = if (selectedEngine == AiEngine.GEMINI) "gemini_disconnect_button" else "groq_disconnect_button",
                                deleteTestTag = if (selectedEngine == AiEngine.GEMINI) "gemini_delete_button" else "groq_delete_button",
                                onSave = { onSave(activeProvider) },
                                onDisconnect = { onDisconnect(activeProvider, false) },
                                onDeleteKey = { onDisconnect(activeProvider, true) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiKeyOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    showPlainText: Boolean,
    onToggleVisibility: () -> Unit,
    testTagInput: String,
    testTagEye: String
) {
    val forge = LocalForgeColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagInput),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = if (showPlainText) JetBrainsMonoFamily else MaterialTheme.typography.bodyLarge.fontFamily,
            fontSize = 14.5.sp
        ),
        placeholder = {
            Text(
                text = placeholder,
                color = forge.textSecondary,
                fontSize = 14.5.sp
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.VpnKey,
                contentDescription = null,
                tint = forge.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(testTagEye)
            ) {
                Icon(
                    imageVector = if (showPlainText) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (showPlainText) "Hide API Key" else "Show API Key",
                    tint = forge.textSecondary
                )
            }
        },
        visualTransformation = if (showPlainText) VisualTransformation.None else PasswordVisualTransformation(),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ForgeCyan,
            unfocusedBorderColor = ForgeInputBorder,
            focusedContainerColor = forge.cardSurface,
            unfocusedContainerColor = forge.cardSurface,
            focusedTextColor = forge.textPrimary,
            unfocusedTextColor = forge.textPrimary,
            cursorColor = ForgeCyan
        )
    )
}

@Composable
private fun EnginePillButton(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    testTag: String,
    onClick: () -> Unit
) {
    val forge = LocalForgeColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ForgeEmeraldFill else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) ForgeEmeraldAccent.copy(alpha = 0.5f) else ForgeInputBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                color = if (selected) Color.White else forge.textSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.5.sp
            )
        }
    }
}

@Composable
private fun ConnectionBadgePill(status: ConnectionStatus) {
    val (bg, fg, label) = when (status) {
        ConnectionStatus.NotConfigured -> Triple(ForgeButtonDisabledBg, ForgeButtonDisabledText, "Not Connected")
        ConnectionStatus.SavedUnverified -> Triple(Color(0xFF2E2716), ForgeAmber, "Saved")
        ConnectionStatus.Checking -> Triple(Color(0xFF162E45), ForgeCyan, "Checking...")
        is ConnectionStatus.Connected -> Triple(ForgeTealBadgeBg, ForgeEmeraldAccent, "Connected")
        is ConnectionStatus.Error -> Triple(ForgeErrorBg, ForgeError, "Failed")
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ConnectionDetailsBanner(status: ConnectionStatus) {
    when (status) {
        is ConnectionStatus.Connected -> {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ForgeTealBadgeBg)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = ForgeEmeraldAccent,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = status.summary,
                        color = ForgeEmeraldAccent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!status.scopesOrModel.isNullOrBlank()) {
                        Text(
                            text = status.scopesOrModel,
                            color = LocalForgeColors.current.textSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
        is ConnectionStatus.Error -> {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ForgeErrorBg)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = ForgeError,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = status.message,
                    color = ForgeError,
                    fontSize = 12.5.sp
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun SecondaryKeyActionsRow(
    canSave: Boolean,
    canDisconnect: Boolean,
    saveTestTag: String,
    disconnectTestTag: String,
    deleteTestTag: String,
    onSave: () -> Unit,
    onDisconnect: () -> Unit,
    onDeleteKey: () -> Unit
) {
    val forge = LocalForgeColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onSave,
            enabled = canSave,
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .testTag(saveTestTag),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (canSave) ForgeInputBorder else forge.cardBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = forge.textPrimary,
                disabledContentColor = forge.textMuted
            ),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Save", fontSize = 12.5.sp, maxLines = 1)
        }

        OutlinedButton(
            onClick = onDisconnect,
            enabled = canDisconnect,
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .testTag(disconnectTestTag),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (canDisconnect) ForgeInputBorder else forge.cardBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = ForgeAmber,
                disabledContentColor = forge.textMuted
            ),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(Icons.Outlined.LinkOff, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Disconnect", fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        OutlinedButton(
            onClick = onDeleteKey,
            enabled = canDisconnect,
            modifier = Modifier
                .height(42.dp)
                .testTag(deleteTestTag),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (canDisconnect) ForgeError.copy(alpha = 0.45f) else forge.cardBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = ForgeError,
                disabledContentColor = forge.textMuted
            ),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Key", modifier = Modifier.size(16.dp))
        }
    }
}
