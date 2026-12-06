package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.ApiProvider
import com.example.data.model.ImportedProject
import com.example.ui.DroidForgeViewModel
import com.example.ui.screens.ApiSettingsScreen
import com.example.ui.screens.ApkAnalyzerScreen
import com.example.ui.screens.BuildApkScreen
import com.example.ui.screens.BuildHistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveHtmlRunnerScreen
import com.example.ui.screens.ProjectWorkspaceScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WebsiteToApkScreen
import com.example.ui.theme.DroidForgeTheme
import com.example.ui.theme.ForgeCardElevated
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeTextPrimary
import java.io.File

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val API_SETTINGS = "api_settings/{provider}"
    const val WORKSPACE = "workspace"
    const val HTML_RUNNER = "html_runner"
    const val APK_ANALYZER = "apk_analyzer"
    const val BUILD_APK = "build_apk"
    const val BUILD_HISTORY = "build_history"
    const val WEBSITE_TO_APK = "website_to_apk"

    fun apiSettings(provider: ApiProvider) = "api_settings/${provider.name}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidForgeApp()
        }
    }
}

@Composable
fun DroidForgeApp(viewModel: DroidForgeViewModel = viewModel()) {
    val themeStyle by viewModel.themeStyle.collectAsStateWithLifecycle()
    val buildMode by viewModel.buildMode.collectAsStateWithLifecycle()
    val buildVariant by viewModel.buildVariant.collectAsStateWithLifecycle()
    val autoSaveEnabled by viewModel.autoSaveEnabled.collectAsStateWithLifecycle()
    val sdkConfig by viewModel.sdkConfig.collectAsStateWithLifecycle()
    val gradleConfig by viewModel.gradleConfig.collectAsStateWithLifecycle()
    val signingConfig by viewModel.signingConfig.collectAsStateWithLifecycle()
    val buildHistory by viewModel.buildHistory.collectAsStateWithLifecycle()

    val githubState by viewModel.githubState.collectAsStateWithLifecycle()
    val geminiState by viewModel.geminiState.collectAsStateWithLifecycle()
    val groqState by viewModel.groqState.collectAsStateWithLifecycle()
    val selectedEngine by viewModel.selectedEngine.collectAsStateWithLifecycle()

    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val projectIssues by viewModel.projectScanIssues.collectAsStateWithLifecycle()
    val editorJumpTarget by viewModel.editorJumpTarget.collectAsStateWithLifecycle()
    val apkAnalysis by viewModel.apkAnalysis.collectAsStateWithLifecycle()

    val deviceResources by viewModel.deviceResources.collectAsStateWithLifecycle()
    val toolchainReport by viewModel.toolchainReport.collectAsStateWithLifecycle()

    val liveHtmlProject by viewModel.liveHtmlProject.collectAsStateWithLifecycle()
    val liveWebUrl by viewModel.liveWebUrl.collectAsStateWithLifecycle()
    val consoleLogs by viewModel.consoleLogs.collectAsStateWithLifecycle()

    val repos by viewModel.repos.collectAsStateWithLifecycle()
    val selectedRepo by viewModel.selectedRepo.collectAsStateWithLifecycle()
    val repoEntries by viewModel.repoEntries.collectAsStateWithLifecycle()
    val repoCurrentPath by viewModel.repoCurrentPath.collectAsStateWithLifecycle()
    val workflowRuns by viewModel.workflowRuns.collectAsStateWithLifecycle()
    val runArtifacts by viewModel.runArtifacts.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val localCompileReport by viewModel.localCompileReport.collectAsStateWithLifecycle()
    val structuredBuildErrors by viewModel.structuredBuildErrors.collectAsStateWithLifecycle()
    val buildStageLogs by viewModel.buildStageLogs.collectAsStateWithLifecycle()
    val activeBuildJobs by viewModel.activeBuildJobs.collectAsStateWithLifecycle()
    val isBuildPolling by viewModel.isBuildPolling.collectAsStateWithLifecycle()
    val isLocalBuilding by viewModel.isLocalBuilding.collectAsStateWithLifecycle()
    val compiledApkFile by viewModel.compiledApkFile.collectAsStateWithLifecycle()
    val buildErrorInput by viewModel.buildErrorInput.collectAsStateWithLifecycle()
    val aiErrorAnalysis by viewModel.aiErrorAnalysis.collectAsStateWithLifecycle()
    val isAiAnalyzing by viewModel.isAiAnalyzing.collectAsStateWithLifecycle()
    val aiCodeReview by viewModel.aiCodeReview.collectAsStateWithLifecycle()
    val isAiReviewingCode by viewModel.isAiReviewingCode.collectAsStateWithLifecycle()

    val probeResult by viewModel.probeResult.collectAsStateWithLifecycle()
    val isProbingUrl by viewModel.isProbingUrl.collectAsStateWithLifecycle()

    val isBusyGlobal by viewModel.isBusyGlobal.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    // SAF File Pickers (Zero broad storage permissions required)
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importZipProject(uri) {
                navController.navigate(Routes.WORKSPACE)
            }
        }
    }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.analyzeApkUri(uri) {
                navController.navigate(Routes.APK_ANALYZER)
            }
        }
    }

    val htmlPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importHtmlProject(uri) {
                navController.navigate(Routes.HTML_RUNNER)
            }
        }
    }

    var pendingExportProject by remember { mutableStateOf<ImportedProject?>(null) }
    val exportZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val proj = pendingExportProject
        if (uri != null && proj != null) {
            viewModel.exportProjectZip(proj, uri)
        }
        pendingExportProject = null
    }

    val saveIconLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) viewModel.saveApkIcon(uri)
    }

    var pendingExtractEntry by remember { mutableStateOf<String?>(null) }
    val extractEntryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val entry = pendingExtractEntry
        if (uri != null && entry != null) {
            viewModel.extractApkEntry(entry, uri)
        }
        pendingExtractEntry = null
    }

    val exportCompiledApkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCompiledApkToUri(uri)
        }
    }

    var pendingHistoryExportApk by remember { mutableStateOf<File?>(null) }
    val exportHistoryApkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        val file = pendingHistoryExportApk
        if (uri != null && file != null) {
            viewModel.exportApkFileToUri(file, uri)
        }
        pendingHistoryExportApk = null
    }

    DroidForgeTheme(themeStyle = themeStyle) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        savedProjects = savedProjects,
                        buildHistoryCount = buildHistory.size,
                        deviceResources = deviceResources,
                        toolchainReport = toolchainReport,
                        onCreateNewProject = { config ->
                            viewModel.createNewProject(config) {
                                navController.navigate(Routes.WORKSPACE)
                            }
                        },
                        onImportZipClick = {
                            zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                        },
                        onImportApkClick = {
                            apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                        },
                        onImportHtmlClick = {
                            htmlPicker.launch(arrayOf("text/html", "text/plain", "*/*"))
                        },
                        onOpenHtmlRunnerClick = {
                            navController.navigate(Routes.HTML_RUNNER)
                        },
                        onOpenApkAnalyzerClick = {
                            navController.navigate(Routes.APK_ANALYZER)
                        },
                        onOpenBuildApkClick = {
                            navController.navigate(Routes.BUILD_APK)
                        },
                        onOpenBuildHistoryClick = {
                            navController.navigate(Routes.BUILD_HISTORY)
                        },
                        onOpenWebsiteToApkClick = {
                            navController.navigate(Routes.WEBSITE_TO_APK)
                        },
                        onOpenProjectDetail = { project ->
                            viewModel.selectProject(project)
                            navController.navigate(Routes.WORKSPACE)
                        },
                        onDeleteProject = viewModel::deleteSavedProject,
                        onOpenSettings = {
                            navController.navigate(Routes.SETTINGS)
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        githubState = githubState,
                        geminiState = geminiState,
                        groqState = groqState,
                        currentTheme = themeStyle,
                        buildMode = buildMode,
                        buildVariant = buildVariant,
                        sdkConfig = sdkConfig,
                        gradleConfig = gradleConfig,
                        signingConfig = signingConfig,
                        toolchainReport = toolchainReport,
                        isKeyStoreActive = viewModel.isKeyStoreActive,
                        onSelectTheme = viewModel::setThemeStyle,
                        onSelectBuildMode = viewModel::setBuildMode,
                        onSelectBuildVariant = viewModel::setBuildVariant,
                        onSaveSdkConfig = viewModel::saveSdkConfig,
                        onSaveGradleConfig = viewModel::saveGradleConfig,
                        onSaveSigningConfig = viewModel::saveSigningConfig,
                        onClearSigningPasswords = viewModel::clearSigningPasswords,
                        onOpenApiSettings = { provider ->
                            navController.navigate(Routes.apiSettings(provider))
                        },
                        onWipeAllKeys = viewModel::wipeAllStoredKeys,
                        onClearProjectCache = viewModel::clearSavedProjects,
                        onClearBuildHistory = viewModel::clearBuildHistory,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.API_SETTINGS) { backStackEntry ->
                    val arg = backStackEntry.arguments?.getString("provider")
                    val focusProvider = runCatching { ApiProvider.valueOf(arg ?: "GITHUB") }
                        .getOrDefault(ApiProvider.GITHUB)

                    ApiSettingsScreen(
                        focusProvider = focusProvider,
                        githubState = githubState,
                        geminiState = geminiState,
                        groqState = groqState,
                        selectedEngine = selectedEngine,
                        onSelectEngine = viewModel::selectAiEngine,
                        onInputChanged = viewModel::onProviderInputChanged,
                        onConnect = { provider -> viewModel.verifyAndConnectProvider(provider) },
                        onSave = viewModel::saveProviderKeyOnly,
                        onDisconnect = viewModel::disconnectProvider,
                        onClose = { navController.popBackStack() }
                    )
                }

                composable(Routes.WORKSPACE) {
                    ProjectWorkspaceScreen(
                        project = activeProject,
                        scanIssues = projectIssues,
                        autoSaveEnabled = autoSaveEnabled,
                        editorJumpTarget = editorJumpTarget,
                        selectedEngine = selectedEngine,
                        aiCodeReview = aiCodeReview,
                        isAiReviewingCode = isAiReviewingCode,
                        onToggleAutoSave = viewModel::setAutoSaveEnabled,
                        onSaveFile = viewModel::saveProjectFile,
                        onCreateFile = viewModel::createProjectFile,
                        onCreateFolder = viewModel::createProjectFolder,
                        onRenameEntry = viewModel::renameProjectEntry,
                        onDeleteEntry = viewModel::deleteProjectEntry,
                        onAnalyzeCodeFile = viewModel::analyzeOpenCodeFile,
                        onClearCodeReview = viewModel::clearAiCodeReview,
                        onClearJumpTarget = viewModel::clearEditorJumpTarget,
                        onRunHtml = { proj ->
                            viewModel.openProjectInHtmlRunner(proj)
                            navController.navigate(Routes.HTML_RUNNER)
                        },
                        onWrapHtmlToApk = { proj ->
                            viewModel.wrapHtmlAsAndroidProject(proj) {
                                navController.navigate(Routes.BUILD_APK)
                            }
                        },
                        onOpenBuildApk = {
                            navController.navigate(Routes.BUILD_APK)
                        },
                        onExportZip = { proj ->
                            pendingExportProject = proj
                            exportZipLauncher.launch("${proj.name}.zip")
                        },
                        onSendIssuesToAi = { issuesText ->
                            viewModel.updateBuildErrorInput(issuesText)
                            navController.navigate(Routes.BUILD_APK)
                            viewModel.analyzeBuildError(issuesText)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.HTML_RUNNER) {
                    LiveHtmlRunnerScreen(
                        project = liveHtmlProject,
                        urlOverride = liveWebUrl,
                        consoleLogs = consoleLogs,
                        onImportHtmlClick = {
                            htmlPicker.launch(arrayOf("text/html", "text/plain", "*/*"))
                        },
                        onSaveHtmlCode = { proj, rel, content ->
                            viewModel.saveProjectFile(proj, rel, content, false)
                        },
                        onPackageAsApk = { proj ->
                            viewModel.wrapHtmlAsAndroidProject(proj) {
                                navController.navigate(Routes.BUILD_APK)
                            }
                        },
                        onAppendLog = viewModel::appendConsoleLog,
                        onClearLogs = viewModel::clearConsoleLogs,
                        onFixErrorWithAi = { errText, target ->
                            viewModel.updateBuildErrorInput(errText)
                            navController.navigate(Routes.BUILD_APK)
                            viewModel.analyzeBuildError(errText, target)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.APK_ANALYZER) {
                    ApkAnalyzerScreen(
                        analysis = apkAnalysis,
                        onPickApkClick = {
                            apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                        },
                        onSaveIconClick = {
                            val name = apkAnalysis?.appName?.replace(Regex("[^a-zA-Z0-9_-]"), "_") ?: "app_icon"
                            saveIconLauncher.launch("${name}_icon.png")
                        },
                        onExtractEntryClick = { entryPath ->
                            pendingExtractEntry = entryPath
                            extractEntryLauncher.launch(entryPath.substringAfterLast('/'))
                        },
                        onExtractWebAppClick = {
                            viewModel.extractEmbeddedWebApp {
                                navController.navigate(Routes.HTML_RUNNER)
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.BUILD_APK) {
                    BuildApkScreen(
                        activeProject = activeProject,
                        buildMode = buildMode,
                        buildVariant = buildVariant,
                        deviceResources = deviceResources,
                        toolchainReport = toolchainReport,
                        sdkConfig = sdkConfig,
                        gradleConfig = gradleConfig,
                        signingConfig = signingConfig,
                        githubState = githubState,
                        geminiState = geminiState,
                        groqState = groqState,
                        selectedEngine = selectedEngine,
                        repos = repos,
                        selectedRepo = selectedRepo,
                        repoEntries = repoEntries,
                        repoCurrentPath = repoCurrentPath,
                        workflowRuns = workflowRuns,
                        runArtifacts = runArtifacts,
                        uploadProgress = uploadProgress,
                        localCompileReport = localCompileReport,
                        structuredBuildErrors = structuredBuildErrors,
                        buildStageLogs = buildStageLogs,
                        activeBuildJobs = activeBuildJobs,
                        isBuildPolling = isBuildPolling,
                        isLocalBuilding = isLocalBuilding,
                        compiledApkFile = compiledApkFile,
                        buildErrorInput = buildErrorInput,
                        aiAnalysis = aiErrorAnalysis,
                        isAiAnalyzing = isAiAnalyzing,
                        onSelectBuildMode = viewModel::setBuildMode,
                        onSelectBuildVariant = viewModel::setBuildVariant,
                        onRefreshToolchain = viewModel::refreshDeviceAndToolchain,
                        onRunLocalCheck = { viewModel.runLocalCompileCheck() },
                        onRunFullLocalBuild = { viewModel.runFullLocalApkBuild() },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenBuildHistory = { navController.navigate(Routes.BUILD_HISTORY) },
                        onOpenFileInEditor = { path, line ->
                            viewModel.setEditorJumpTarget(path, line)
                            navController.navigate(Routes.WORKSPACE)
                        },
                        onSelectEngine = viewModel::selectAiEngine,
                        onRefreshRepos = viewModel::loadGitHubRepos,
                        onSelectRepo = viewModel::selectRepository,
                        onBrowsePath = viewModel::browseRepoPath,
                        onCreateRepoAndUpload = viewModel::createRepoAndUploadActiveProject,
                        onUploadActiveProject = { proj, skipGate ->
                            viewModel.uploadProjectToSelectedRepo(proj, skipLocalGate = skipGate)
                        },
                        onTriggerBuild = viewModel::triggerWorkflowBuild,
                        onRefreshRuns = viewModel::refreshWorkflowRuns,
                        onDownloadArtifact = viewModel::downloadArtifactApk,
                        onExportCompiledApk = {
                            val name = compiledApkFile?.name ?: "droidforge-app-debug.apk"
                            exportCompiledApkLauncher.launch(name)
                        },
                        onRenameCompiledApk = viewModel::renameCompiledApk,
                        onInspectCompiledApk = {
                            val file = compiledApkFile
                            if (file != null && file.exists()) {
                                viewModel.inspectLocalApkFile(file) {
                                    navController.navigate(Routes.APK_ANALYZER)
                                }
                            } else {
                                navController.navigate(Routes.APK_ANALYZER)
                            }
                        },
                        onLoadFailedRunLogs = viewModel::loadFailureLogsFromRun,
                        onBuildErrorInputChange = viewModel::updateBuildErrorInput,
                        onAnalyzeBuildError = { text -> viewModel.analyzeBuildError(text) },
                        onApplyAndVerifyAiFix = viewModel::applyAndVerifyAiFix,
                        onShowMessage = viewModel::showBanner,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.BUILD_HISTORY) {
                    BuildHistoryScreen(
                        records = buildHistory,
                        onExportApk = { file ->
                            pendingHistoryExportApk = file
                            exportHistoryApkLauncher.launch(file.name)
                        },
                        onRenameApk = viewModel::renameHistoryApk,
                        onInspectApk = { file ->
                            viewModel.inspectLocalApkFile(file) {
                                navController.navigate(Routes.APK_ANALYZER)
                            }
                        },
                        onAnalyzeFailureWithAi = { errorText ->
                            viewModel.updateBuildErrorInput(errorText)
                            navController.navigate(Routes.BUILD_APK)
                            viewModel.analyzeBuildError(errorText)
                        },
                        onDeleteRecord = viewModel::deleteBuildHistoryRecord,
                        onShowMessage = viewModel::showBanner,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.WEBSITE_TO_APK) {
                    WebsiteToApkScreen(
                        probeResult = probeResult,
                        isProbingUrl = isProbingUrl,
                        onProbeUrl = viewModel::probeWebsiteUrl,
                        onPreviewUrl = { url ->
                            viewModel.openUrlInSandbox(url)
                            navController.navigate(Routes.HTML_RUNNER)
                        },
                        onGenerateProject = { config ->
                            viewModel.generateWebsiteApkProject(config) {
                                navController.navigate(Routes.WORKSPACE)
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Global loading overlay
            AnimatedVisibility(
                visible = isBusyGlobal,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99050910)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ForgeCyan)
                }
            }

            // Snackbar host
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .fillMaxWidth()
            ) { data ->
                Snackbar(
                    containerColor = ForgeCardElevated,
                    contentColor = ForgeTextPrimary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(data.visuals.message)
                }
            }
        }
    }
}
