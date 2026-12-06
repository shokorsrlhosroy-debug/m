package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BuildHistoryRepository
import com.example.data.local.DroidForgeDatabase
import com.example.data.model.AiCodeReviewResult
import com.example.data.model.AiEngine
import com.example.data.model.AiErrorAnalysis
import com.example.data.model.ApiProvider
import com.example.data.model.ApkAnalysisResult
import com.example.data.model.AppThemeStyle
import com.example.data.model.BuildHistoryRecord
import com.example.data.model.BuildMode
import com.example.data.model.BuildVariant
import com.example.data.model.ConnectionStatus
import com.example.data.model.ConsoleLogEntry
import com.example.data.model.DeviceResourcesSnapshot
import com.example.data.model.GitHubArtifact
import com.example.data.model.GitHubJobDetail
import com.example.data.model.GitHubRepoSummary
import com.example.data.model.GitHubWorkflowRun
import com.example.data.model.GradleConfig
import com.example.data.model.ImportedProject
import com.example.data.model.LocalCompileReport
import com.example.data.model.NewProjectConfig
import com.example.data.model.ProjectType
import com.example.data.model.ProviderUiState
import com.example.data.model.SdkConfig
import com.example.data.model.SigningConfig
import com.example.data.model.StructuredBuildError
import com.example.data.model.ToolchainAuditReport
import com.example.data.model.WebsiteApkConfig
import com.example.data.remote.AiEngineRepository
import com.example.data.remote.GitHubRepository
import com.example.data.remote.RepoContentEntry
import com.example.data.security.SecretRedactor
import com.example.data.security.SecureKeyManager
import com.example.domain.AndroidProjectGenerator
import com.example.domain.ApkAnalyzer
import com.example.domain.DeviceResourceMonitor
import com.example.domain.ErrorLogParser
import com.example.domain.LocalBuildCompiler
import com.example.domain.ProjectImporter
import com.example.domain.ToolchainManager
import com.example.domain.WebsiteApkGenerator
import com.example.domain.WebsiteProbeResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class DroidForgeViewModel(application: Application) : AndroidViewModel(application) {

    private val keyManager = SecureKeyManager(application.applicationContext)
    private val buildHistoryRepo = BuildHistoryRepository(
        DroidForgeDatabase.getInstance(application.applicationContext).buildHistoryDao()
    )
    private val gitHubRepo = GitHubRepository()
    private val aiRepo = AiEngineRepository()

    val selectedEngine: StateFlow<AiEngine> = keyManager.selectedEngineFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AiEngine.GEMINI)

    val themeStyle: StateFlow<AppThemeStyle> = keyManager.themeStyleFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppThemeStyle.DEEP_NAVY)

    val buildMode: StateFlow<BuildMode> = keyManager.buildModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BuildMode.LOCAL)

    val buildVariant: StateFlow<BuildVariant> = keyManager.buildVariantFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BuildVariant.DEBUG)

    val autoSaveEnabled: StateFlow<Boolean> = keyManager.autoSaveFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val sdkConfig: StateFlow<SdkConfig> = keyManager.sdkConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SdkConfig())

    val gradleConfig: StateFlow<GradleConfig> = keyManager.gradleConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GradleConfig())

    val signingConfig: StateFlow<SigningConfig> = keyManager.signingConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SigningConfig())

    val buildHistory: StateFlow<List<BuildHistoryRecord>> = buildHistoryRepo.allBuilds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _githubState = MutableStateFlow(ProviderUiState())
    val githubState: StateFlow<ProviderUiState> = _githubState.asStateFlow()

    private val _geminiState = MutableStateFlow(ProviderUiState())
    val geminiState: StateFlow<ProviderUiState> = _geminiState.asStateFlow()

    private val _groqState = MutableStateFlow(ProviderUiState())
    val groqState: StateFlow<ProviderUiState> = _groqState.asStateFlow()

    private val _savedProjects = MutableStateFlow<List<ImportedProject>>(emptyList())
    val savedProjects: StateFlow<List<ImportedProject>> = _savedProjects.asStateFlow()

    private val _activeProject = MutableStateFlow<ImportedProject?>(null)
    val activeProject: StateFlow<ImportedProject?> = _activeProject.asStateFlow()

    private val _projectScanIssues = MutableStateFlow<List<String>>(emptyList())
    val projectScanIssues: StateFlow<List<String>> = _projectScanIssues.asStateFlow()

    private val _editorJumpTarget = MutableStateFlow<Pair<String, Int?>?>(null)
    val editorJumpTarget: StateFlow<Pair<String, Int?>?> = _editorJumpTarget.asStateFlow()

    private val _apkAnalysis = MutableStateFlow<ApkAnalysisResult?>(null)
    val apkAnalysis: StateFlow<ApkAnalysisResult?> = _apkAnalysis.asStateFlow()

    private val _isBusyGlobal = MutableStateFlow(false)
    val isBusyGlobal: StateFlow<Boolean> = _isBusyGlobal.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Device & Toolchain telemetry
    private val _deviceResources = MutableStateFlow(DeviceResourceMonitor.capture(application.applicationContext))
    val deviceResources: StateFlow<DeviceResourcesSnapshot> = _deviceResources.asStateFlow()

    private val _toolchainReport = MutableStateFlow<ToolchainAuditReport?>(null)
    val toolchainReport: StateFlow<ToolchainAuditReport?> = _toolchainReport.asStateFlow()

    // Live HTML Runner state
    private val _liveHtmlProject = MutableStateFlow<ImportedProject?>(null)
    val liveHtmlProject: StateFlow<ImportedProject?> = _liveHtmlProject.asStateFlow()

    private val _liveWebUrl = MutableStateFlow<String?>(null)
    val liveWebUrl: StateFlow<String?> = _liveWebUrl.asStateFlow()

    private val _consoleLogs = MutableStateFlow<List<ConsoleLogEntry>>(emptyList())
    val consoleLogs: StateFlow<List<ConsoleLogEntry>> = _consoleLogs.asStateFlow()

    // GitHub Workspace & Build APK state
    private val _repos = MutableStateFlow<List<GitHubRepoSummary>>(emptyList())
    val repos: StateFlow<List<GitHubRepoSummary>> = _repos.asStateFlow()

    private val _selectedRepo = MutableStateFlow<GitHubRepoSummary?>(null)
    val selectedRepo: StateFlow<GitHubRepoSummary?> = _selectedRepo.asStateFlow()

    private val _repoEntries = MutableStateFlow<List<RepoContentEntry>>(emptyList())
    val repoEntries: StateFlow<List<RepoContentEntry>> = _repoEntries.asStateFlow()

    private val _repoCurrentPath = MutableStateFlow("")
    val repoCurrentPath: StateFlow<String> = _repoCurrentPath.asStateFlow()

    private val _workflowRuns = MutableStateFlow<List<GitHubWorkflowRun>>(emptyList())
    val workflowRuns: StateFlow<List<GitHubWorkflowRun>> = _workflowRuns.asStateFlow()

    private val _runArtifacts = MutableStateFlow<List<GitHubArtifact>>(emptyList())
    val runArtifacts: StateFlow<List<GitHubArtifact>> = _runArtifacts.asStateFlow()

    private val _uploadProgress = MutableStateFlow<String?>(null)
    val uploadProgress: StateFlow<String?> = _uploadProgress.asStateFlow()

    private val _buildErrorInput = MutableStateFlow("")
    val buildErrorInput: StateFlow<String> = _buildErrorInput.asStateFlow()

    private val _structuredBuildErrors = MutableStateFlow<List<StructuredBuildError>>(emptyList())
    val structuredBuildErrors: StateFlow<List<StructuredBuildError>> = _structuredBuildErrors.asStateFlow()

    private val _aiErrorAnalysis = MutableStateFlow<AiErrorAnalysis?>(null)
    val aiErrorAnalysis: StateFlow<AiErrorAnalysis?> = _aiErrorAnalysis.asStateFlow()

    private val _isAiAnalyzing = MutableStateFlow(false)
    val isAiAnalyzing: StateFlow<Boolean> = _isAiAnalyzing.asStateFlow()

    private val _aiCodeReview = MutableStateFlow<AiCodeReviewResult?>(null)
    val aiCodeReview: StateFlow<AiCodeReviewResult?> = _aiCodeReview.asStateFlow()

    private val _isAiReviewingCode = MutableStateFlow(false)
    val isAiReviewingCode: StateFlow<Boolean> = _isAiReviewingCode.asStateFlow()

    // Live Compile & Cloud Build Terminal state
    private val _localCompileReport = MutableStateFlow<LocalCompileReport?>(null)
    val localCompileReport: StateFlow<LocalCompileReport?> = _localCompileReport.asStateFlow()

    private val _buildStageLogs = MutableStateFlow<List<String>>(emptyList())
    val buildStageLogs: StateFlow<List<String>> = _buildStageLogs.asStateFlow()

    private val _activeBuildJobs = MutableStateFlow<List<GitHubJobDetail>>(emptyList())
    val activeBuildJobs: StateFlow<List<GitHubJobDetail>> = _activeBuildJobs.asStateFlow()

    private val _isBuildPolling = MutableStateFlow(false)
    val isBuildPolling: StateFlow<Boolean> = _isBuildPolling.asStateFlow()

    private val _isLocalBuilding = MutableStateFlow(false)
    val isLocalBuilding: StateFlow<Boolean> = _isLocalBuilding.asStateFlow()

    private val _compiledApkFile = MutableStateFlow<File?>(null)
    val compiledApkFile: StateFlow<File?> = _compiledApkFile.asStateFlow()

    // Website to APK state
    private val _probeResult = MutableStateFlow<WebsiteProbeResult?>(null)
    val probeResult: StateFlow<WebsiteProbeResult?> = _probeResult.asStateFlow()

    private val _isProbingUrl = MutableStateFlow(false)
    val isProbingUrl: StateFlow<Boolean> = _isProbingUrl.asStateFlow()

    val isKeyStoreActive: Boolean = keyManager.isAndroidKeyStoreAvailable()

    private var verifiedGeminiModel: String? = null
    private var verifiedGroqModel: String? = null
    private var buildPollingJob: Job? = null

    init {
        loadInitialKeysAndProjects()
        refreshDeviceAndToolchain()
    }

    private fun loadInitialKeysAndProjects() {
        viewModelScope.launch {
            _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())

            val ghKey = keyManager.getApiKey(ApiProvider.GITHUB)
            val ghMeta = keyManager.getProviderMeta(ApiProvider.GITHUB)
            if (!ghKey.isNullOrBlank()) {
                _githubState.value = ProviderUiState(
                    inputKey = ghKey,
                    hasSavedKey = true,
                    status = ConnectionStatus.SavedUnverified
                )
                verifyAndConnectProvider(ApiProvider.GITHUB, ghKey, saveKey = false)
            } else if (!ghMeta.isNullOrBlank()) {
                keyManager.saveProviderMeta(ApiProvider.GITHUB, null)
            }

            val gemKey = keyManager.getApiKey(ApiProvider.GEMINI)
            if (!gemKey.isNullOrBlank()) {
                _geminiState.value = ProviderUiState(
                    inputKey = gemKey,
                    hasSavedKey = true,
                    status = ConnectionStatus.SavedUnverified
                )
                verifyAndConnectProvider(ApiProvider.GEMINI, gemKey, saveKey = false)
            }

            val groqKey = keyManager.getApiKey(ApiProvider.GROQ)
            if (!groqKey.isNullOrBlank()) {
                _groqState.value = ProviderUiState(
                    inputKey = groqKey,
                    hasSavedKey = true,
                    status = ConnectionStatus.SavedUnverified
                )
                verifyAndConnectProvider(ApiProvider.GROQ, groqKey, saveKey = false)
            }
        }
    }

    fun refreshDeviceAndToolchain() {
        viewModelScope.launch {
            _deviceResources.value = DeviceResourceMonitor.capture(getApplication())
            _toolchainReport.value = ToolchainManager.auditToolchain(getApplication(), sdkConfig.value)
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun selectAiEngine(engine: AiEngine) {
        viewModelScope.launch { keyManager.setSelectedEngine(engine) }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch { keyManager.setThemeStyle(style) }
    }

    fun setBuildMode(mode: BuildMode) {
        viewModelScope.launch { keyManager.setBuildMode(mode) }
    }

    fun setBuildVariant(variant: BuildVariant) {
        viewModelScope.launch { keyManager.setBuildVariant(variant) }
    }

    fun setAutoSaveEnabled(enabled: Boolean) {
        viewModelScope.launch { keyManager.setAutoSaveEnabled(enabled) }
    }

    fun saveSdkConfig(config: SdkConfig) {
        viewModelScope.launch {
            keyManager.saveSdkConfig(config)
            _toolchainReport.value = ToolchainManager.auditToolchain(getApplication(), config)
            _statusBanner.value = "Android SDK configuration saved."
        }
    }

    fun saveGradleConfig(config: GradleConfig) {
        viewModelScope.launch {
            keyManager.saveGradleConfig(config)
            _statusBanner.value = "Gradle build configuration saved."
        }
    }

    fun saveSigningConfig(
        useCustomRelease: Boolean,
        keystorePath: String,
        keyAlias: String,
        storePassword: String?,
        keyPassword: String?
    ) {
        viewModelScope.launch {
            keyManager.saveSigningConfig(useCustomRelease, keystorePath, keyAlias, storePassword, keyPassword)
            _statusBanner.value = "Signing configuration encrypted and saved."
        }
    }

    fun clearSigningPasswords() {
        viewModelScope.launch {
            keyManager.clearSigningPasswords()
            _statusBanner.value = "Custom signing passwords removed."
        }
    }

    fun onProviderInputChanged(provider: ApiProvider, value: String) {
        stateFlowFor(provider).update { it.copy(inputKey = value) }
    }

    fun saveProviderKeyOnly(provider: ApiProvider) {
        viewModelScope.launch {
            val flow = stateFlowFor(provider)
            val raw = flow.value.inputKey.trim()
            if (raw.isEmpty()) {
                flow.update { it.copy(status = ConnectionStatus.Error("Enter a valid key before saving.")) }
                return@launch
            }
            keyManager.saveApiKey(provider, raw)
            val currentStatus = flow.value.status
            flow.update {
                it.copy(
                    inputKey = raw,
                    hasSavedKey = true,
                    status = if (currentStatus is ConnectionStatus.Connected) currentStatus else ConnectionStatus.SavedUnverified
                )
            }
            _statusBanner.value = "${provider.displayName} key encrypted with Android KeyStore."
        }
    }

    fun verifyAndConnectProvider(provider: ApiProvider, overrideKey: String? = null, saveKey: Boolean = true) {
        viewModelScope.launch {
            val flow = stateFlowFor(provider)
            val keyToUse = (overrideKey ?: flow.value.inputKey).trim()
            if (keyToUse.isEmpty()) {
                flow.update { it.copy(status = ConnectionStatus.Error("API key / token cannot be empty.")) }
                return@launch
            }

            flow.update { it.copy(isBusy = true, status = ConnectionStatus.Checking) }

            when (provider) {
                ApiProvider.GITHUB -> {
                    gitHubRepo.verifyToken(keyToUse)
                        .onSuccess { res ->
                            if (saveKey) keyManager.saveApiKey(ApiProvider.GITHUB, keyToUse)
                            keyManager.saveProviderMeta(ApiProvider.GITHUB, res.username)
                            flow.update {
                                it.copy(
                                    inputKey = keyToUse,
                                    hasSavedKey = true,
                                    isBusy = false,
                                    status = ConnectionStatus.Connected(
                                        summary = "Connected as @${res.username}",
                                        scopesOrModel = "Scopes: ${res.scopes}"
                                    )
                                )
                            }
                            loadGitHubRepos()
                        }
                        .onFailure { err ->
                            flow.update {
                                it.copy(
                                    isBusy = false,
                                    status = ConnectionStatus.Error(err.message ?: "GitHub verification failed.")
                                )
                            }
                        }
                }

                ApiProvider.GEMINI -> {
                    aiRepo.verifyGeminiKey(keyToUse)
                        .onSuccess { res ->
                            verifiedGeminiModel = res.activeModel
                            if (saveKey) keyManager.saveApiKey(ApiProvider.GEMINI, keyToUse)
                            keyManager.saveProviderMeta(ApiProvider.GEMINI, res.activeModel)
                            flow.update {
                                it.copy(
                                    inputKey = keyToUse,
                                    hasSavedKey = true,
                                    isBusy = false,
                                    status = ConnectionStatus.Connected(
                                        summary = res.summary,
                                        scopesOrModel = res.activeModel
                                    )
                                )
                            }
                        }
                        .onFailure { err ->
                            flow.update {
                                it.copy(
                                    isBusy = false,
                                    status = ConnectionStatus.Error(err.message ?: "Gemini verification failed.")
                                )
                            }
                        }
                }

                ApiProvider.GROQ -> {
                    aiRepo.verifyGroqKey(keyToUse)
                        .onSuccess { res ->
                            verifiedGroqModel = res.activeModel
                            if (saveKey) keyManager.saveApiKey(ApiProvider.GROQ, keyToUse)
                            keyManager.saveProviderMeta(ApiProvider.GROQ, res.activeModel)
                            flow.update {
                                it.copy(
                                    inputKey = keyToUse,
                                    hasSavedKey = true,
                                    isBusy = false,
                                    status = ConnectionStatus.Connected(
                                        summary = res.summary,
                                        scopesOrModel = res.activeModel
                                    )
                                )
                            }
                        }
                        .onFailure { err ->
                            flow.update {
                                it.copy(
                                    isBusy = false,
                                    status = ConnectionStatus.Error(err.message ?: "Groq verification failed.")
                                )
                            }
                        }
                }
            }
        }
    }

    fun disconnectProvider(provider: ApiProvider, deleteSavedKey: Boolean) {
        viewModelScope.launch {
            if (deleteSavedKey) keyManager.deleteApiKey(provider)
            if (provider == ApiProvider.GITHUB) {
                _repos.value = emptyList()
                _selectedRepo.value = null
                _repoEntries.value = emptyList()
                _workflowRuns.value = emptyList()
            }
            stateFlowFor(provider).update { current ->
                if (deleteSavedKey) {
                    ProviderUiState()
                } else {
                    current.copy(
                        isBusy = false,
                        status = if (current.hasSavedKey) ConnectionStatus.SavedUnverified else ConnectionStatus.NotConfigured
                    )
                }
            }
            _statusBanner.value = if (deleteSavedKey) {
                "${provider.displayName} key deleted from device."
            } else {
                "${provider.displayName} disconnected."
            }
        }
    }

    fun wipeAllStoredKeys() {
        viewModelScope.launch {
            keyManager.wipeAllKeys()
            _githubState.value = ProviderUiState()
            _geminiState.value = ProviderUiState()
            _groqState.value = ProviderUiState()
            _repos.value = emptyList()
            _selectedRepo.value = null
            _statusBanner.value = "All encrypted API keys wiped from Android KeyStore."
        }
    }

    fun clearSavedProjects() {
        viewModelScope.launch {
            ProjectImporter.clearAllSavedProjects(getApplication())
            _savedProjects.value = emptyList()
            _activeProject.value = null
            _statusBanner.value = "Local project cache cleared."
        }
    }

    fun clearBuildHistory() {
        viewModelScope.launch {
            buildHistoryRepo.clearAll()
            _statusBanner.value = "Build history cleared."
        }
    }

    private fun stateFlowFor(provider: ApiProvider): MutableStateFlow<ProviderUiState> = when (provider) {
        ApiProvider.GITHUB -> _githubState
        ApiProvider.GEMINI -> _geminiState
        ApiProvider.GROQ -> _groqState
    }

    // --- Project Creation, Import & File/Folder Management ---
    fun createNewProject(config: NewProjectConfig, onCreated: (ImportedProject) -> Unit) {
        viewModelScope.launch {
            _isBusyGlobal.value = true
            AndroidProjectGenerator.createProject(getApplication(), config)
                .onSuccess { project ->
                    _activeProject.value = project
                    _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(project)
                    _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                    _isBusyGlobal.value = false
                    _statusBanner.value = "Created ${project.name} (${config.template.title})"
                    onCreated(project)
                }
                .onFailure { err ->
                    _isBusyGlobal.value = false
                    _statusBanner.value = err.message ?: "Failed to create Android project."
                }
        }
    }

    fun importZipProject(uri: Uri, onComplete: (ImportedProject) -> Unit = {}) {
        viewModelScope.launch {
            _isBusyGlobal.value = true
            ProjectImporter.importZipFromUri(getApplication(), uri)
                .onSuccess { project ->
                    _activeProject.value = project
                    _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(project)
                    _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                    _isBusyGlobal.value = false
                    onComplete(project)
                }
                .onFailure { err ->
                    _isBusyGlobal.value = false
                    _statusBanner.value = err.message ?: "Failed to import ZIP archive."
                }
        }
    }

    fun importHtmlProject(uri: Uri, onComplete: (ImportedProject) -> Unit = {}) {
        viewModelScope.launch {
            _isBusyGlobal.value = true
            ProjectImporter.importHtmlFromUri(getApplication(), uri)
                .onSuccess { project ->
                    _activeProject.value = project
                    _liveHtmlProject.value = project
                    _liveWebUrl.value = null
                    _consoleLogs.value = emptyList()
                    _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                    _isBusyGlobal.value = false
                    onComplete(project)
                }
                .onFailure { err ->
                    _isBusyGlobal.value = false
                    _statusBanner.value = err.message ?: "Failed to import HTML file."
                }
        }
    }

    fun selectProject(project: ImportedProject) {
        _activeProject.value = project
        _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(project)
    }

    fun deleteSavedProject(project: ImportedProject) {
        viewModelScope.launch {
            ProjectImporter.deleteProject(getApplication(), project)
                .onSuccess {
                    if (_activeProject.value?.id == project.id) _activeProject.value = null
                    _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                    _statusBanner.value = "Deleted ${project.name}"
                }
                .onFailure { err -> _statusBanner.value = err.message ?: "Unable to delete project." }
        }
    }

    fun setEditorJumpTarget(relativePath: String, lineNumber: Int? = null) {
        _editorJumpTarget.value = relativePath to lineNumber
    }

    fun clearEditorJumpTarget() {
        _editorJumpTarget.value = null
    }

    fun openProjectInHtmlRunner(project: ImportedProject) {
        _liveHtmlProject.value = project
        _liveWebUrl.value = null
        _consoleLogs.value = emptyList()
    }

    fun openUrlInSandbox(url: String) {
        _liveWebUrl.value = WebsiteApkGenerator.normalizeUrl(url)
        _consoleLogs.value = emptyList()
    }

    fun appendConsoleLog(level: String, message: String, source: String) {
        val entry = ConsoleLogEntry(
            id = System.nanoTime(),
            level = level,
            message = message,
            source = source
        )
        _consoleLogs.update { (it + entry).takeLast(120) }
    }

    fun clearConsoleLogs() {
        _consoleLogs.value = emptyList()
    }

    fun saveProjectFile(project: ImportedProject, relativePath: String, content: String, silent: Boolean = false) {
        viewModelScope.launch {
            ProjectImporter.writeFileText(project.rootDirPath, relativePath, content)
                .onSuccess {
                    val refreshed = ProjectImporter.inspectProjectDirectory(File(project.rootDirPath), project.name)
                    _activeProject.value = refreshed
                    if (_liveHtmlProject.value?.id == project.id) {
                        _liveHtmlProject.value = refreshed
                    }
                    _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(refreshed)
                    if (!silent) {
                        _statusBanner.value = "Saved $relativePath"
                    }
                }
                .onFailure { err ->
                    _statusBanner.value = err.message ?: "Failed to save file."
                }
        }
    }

    fun createProjectFile(project: ImportedProject, relativePath: String, initialContent: String = "") {
        viewModelScope.launch {
            ProjectImporter.createFile(project.rootDirPath, relativePath, initialContent)
                .onSuccess {
                    val refreshed = ProjectImporter.inspectProjectDirectory(File(project.rootDirPath), project.name)
                    _activeProject.value = refreshed
                    _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(refreshed)
                    _editorJumpTarget.value = relativePath.trim().trimStart('/') to 1
                    _statusBanner.value = "Created $relativePath"
                }
                .onFailure { err -> _statusBanner.value = err.message ?: "Failed to create file." }
        }
    }

    fun createProjectFolder(project: ImportedProject, relativePath: String) {
        viewModelScope.launch {
            ProjectImporter.createFolder(project.rootDirPath, relativePath)
                .onSuccess {
                    val refreshed = ProjectImporter.inspectProjectDirectory(File(project.rootDirPath), project.name)
                    _activeProject.value = refreshed
                    _statusBanner.value = "Created folder $relativePath"
                }
                .onFailure { err -> _statusBanner.value = err.message ?: "Failed to create folder." }
        }
    }

    fun renameProjectEntry(project: ImportedProject, oldRelativePath: String, newName: String) {
        viewModelScope.launch {
            ProjectImporter.renameEntry(project.rootDirPath, oldRelativePath, newName)
                .onSuccess { newRel ->
                    val refreshed = ProjectImporter.inspectProjectDirectory(File(project.rootDirPath), project.name)
                    _activeProject.value = refreshed
                    _editorJumpTarget.value = newRel to null
                    _statusBanner.value = "Renamed to $newName"
                }
                .onFailure { err -> _statusBanner.value = err.message ?: "Rename failed." }
        }
    }

    fun deleteProjectEntry(project: ImportedProject, relativePath: String) {
        viewModelScope.launch {
            ProjectImporter.deleteEntry(project.rootDirPath, relativePath)
                .onSuccess {
                    val refreshed = ProjectImporter.inspectProjectDirectory(File(project.rootDirPath), project.name)
                    _activeProject.value = refreshed
                    _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(refreshed)
                    _statusBanner.value = "Deleted $relativePath"
                }
                .onFailure { err -> _statusBanner.value = err.message ?: "Delete failed." }
        }
    }

    fun exportProjectZip(project: ImportedProject, destUri: Uri) {
        viewModelScope.launch {
            _isBusyGlobal.value = true
            runCatching {
                val out = getApplication<Application>().contentResolver.openOutputStream(destUri)
                    ?: error("Cannot open export file.")
                ProjectImporter.exportDirectoryToZip(File(project.rootDirPath), out).getOrThrow()
            }.onSuccess { count ->
                _isBusyGlobal.value = false
                _statusBanner.value = "Exported $count files to ZIP."
            }.onFailure { err ->
                _isBusyGlobal.value = false
                _statusBanner.value = err.message ?: "ZIP export failed."
            }
        }
    }

    // --- APK Analyzer ---
    fun analyzeApkUri(uri: Uri, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusyGlobal.value = true
            ApkAnalyzer.analyzeApkFromUri(getApplication(), uri)
                .onSuccess { result ->
                    _apkAnalysis.value = result
                    _isBusyGlobal.value = false
                    onComplete()
                }
                .onFailure { err ->
                    _isBusyGlobal.value = false
                    _statusBanner.value = err.message ?: "Failed to inspect APK."
                }
        }
    }

    fun inspectLocalApkFile(file: File, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                ApkAnalyzer.analyzeLocalApk(getApplication(), file, file.name)
            }.onSuccess { result ->
                _apkAnalysis.value = result
                onComplete()
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Failed to inspect APK."
            }
        }
    }

    fun saveApkIcon(destUri: Uri) {
        val bmp = _apkAnalysis.value?.iconBitmap ?: return
        viewModelScope.launch {
            ApkAnalyzer.saveIconPngToUri(getApplication(), bmp, destUri)
                .onSuccess { _statusBanner.value = "APK icon saved as PNG." }
                .onFailure { _statusBanner.value = it.message ?: "Could not save icon." }
        }
    }

    fun extractApkEntry(entryPath: String, destUri: Uri) {
        val apkPath = _apkAnalysis.value?.localApkPath ?: return
        viewModelScope.launch {
            ApkAnalyzer.extractApkEntryToUri(getApplication(), apkPath, entryPath, destUri)
                .onSuccess { _statusBanner.value = "Extracted $entryPath" }
                .onFailure { _statusBanner.value = it.message ?: "Extraction failed." }
        }
    }

    fun extractEmbeddedWebApp(onSuccess: (ImportedProject) -> Unit) {
        val analysis = _apkAnalysis.value ?: return
        viewModelScope.launch {
            _isBusyGlobal.value = true
            ApkAnalyzer.extractWebAssetsToHtmlProject(getApplication(), analysis)
                .onSuccess { project ->
                    _liveHtmlProject.value = project
                    _liveWebUrl.value = null
                    _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                    _isBusyGlobal.value = false
                    onSuccess(project)
                }
                .onFailure { err ->
                    _isBusyGlobal.value = false
                    _statusBanner.value = err.message ?: "No web assets inside APK."
                }
        }
    }

    // --- Website to APK ---
    fun probeWebsiteUrl(rawUrl: String) {
        viewModelScope.launch {
            _isProbingUrl.value = true
            WebsiteApkGenerator.probeWebsite(rawUrl)
                .onSuccess { res ->
                    _probeResult.value = res
                    _isProbingUrl.value = false
                }
                .onFailure { err ->
                    _isProbingUrl.value = false
                    _statusBanner.value = err.message ?: "Could not reach website."
                }
        }
    }

    fun generateWebsiteApkProject(config: WebsiteApkConfig, onCreated: (ImportedProject) -> Unit) {
        viewModelScope.launch {
            _isBusyGlobal.value = true
            WebsiteApkGenerator.generateWebsiteApkProject(getApplication(), config)
                .onSuccess { project ->
                    _activeProject.value = project
                    _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(project)
                    _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                    _isBusyGlobal.value = false
                    _statusBanner.value = "Generated Android Gradle project for ${config.appName}."
                    onCreated(project)
                }
                .onFailure { err ->
                    _isBusyGlobal.value = false
                    _statusBanner.value = err.message ?: "Failed to generate Website APK project."
                }
        }
    }

    fun wrapHtmlAsAndroidProject(project: ImportedProject, onWrapped: (ImportedProject) -> Unit) {
        viewModelScope.launch {
            _isBusyGlobal.value = true
            WebsiteApkGenerator.wrapHtmlProjectAsAndroid(getApplication(), project)
                .onSuccess { wrapped ->
                    _activeProject.value = wrapped
                    _projectScanIssues.value = ProjectImporter.scanProjectForBuildIssues(wrapped)
                    _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                    _isBusyGlobal.value = false
                    _statusBanner.value = "Wrapped ${project.name} into Android Gradle project."
                    onWrapped(wrapped)
                }
                .onFailure { err ->
                    _isBusyGlobal.value = false
                    _statusBanner.value = err.message ?: "Failed to wrap HTML project."
                }
        }
    }

    // --- Independent Local Build Engine ---
    fun runLocalCompileCheck(project: ImportedProject? = _activeProject.value): LocalCompileReport? {
        if (project == null) {
            _statusBanner.value = "Select or create a project first."
            return null
        }
        val report = LocalBuildCompiler.runPreCompileCheck(project)
        _localCompileReport.value = report
        _buildStageLogs.value = report.logs
        _structuredBuildErrors.value = report.structuredErrors
        if (!report.passed) {
            _buildErrorInput.value = report.errors.joinToString("\n")
        }
        return report
    }

    fun runFullLocalApkBuild(project: ImportedProject? = _activeProject.value) {
        if (project == null) {
            _statusBanner.value = "Select or create a project first."
            return
        }
        if (_isLocalBuilding.value) return

        viewModelScope.launch {
            _isLocalBuilding.value = true
            _compiledApkFile.value = null
            _buildStageLogs.value = emptyList()
            _structuredBuildErrors.value = emptyList()

            val startMs = System.currentTimeMillis()
            val variant = buildVariant.value
            val secrets = keyManager.getAllActiveSecrets()
            val signPasswords = keyManager.getSigningPasswords()

            val targetProject = if (project.type == ProjectType.WEB_HTML) {
                appendBuildLog("[LOCAL] Wrapping HTML project into Android Gradle structure...")
                WebsiteApkGenerator.wrapHtmlProjectAsAndroid(getApplication(), project).getOrElse { project }
            } else {
                project
            }

            val report = LocalBuildCompiler.executeLocalBuild(
                context = getApplication(),
                project = targetProject,
                sdkConfig = sdkConfig.value,
                gradleConfig = gradleConfig.value,
                signingConfig = signingConfig.value,
                signingPasswords = signPasswords,
                variant = variant,
                activeSecrets = secrets,
                onLogLine = { line -> appendBuildLog(line) }
            )

            _localCompileReport.value = report
            _toolchainReport.value = report.toolchainReport
            _structuredBuildErrors.value = report.structuredErrors
            _deviceResources.value = DeviceResourceMonitor.capture(getApplication())

            val durationMs = System.currentTimeMillis() - startMs
            val meta = ProjectImporter.extractProjectBuildMetadata(targetProject)
            val apkFile = report.apkProducedPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }

            if (report.passed && apkFile != null) {
                _compiledApkFile.value = apkFile
                val analysis = runCatching {
                    ApkAnalyzer.analyzeLocalApk(getApplication(), apkFile, apkFile.name)
                }.getOrNull()
                if (analysis != null) _apkAnalysis.value = analysis

                buildHistoryRepo.recordBuild(
                    BuildHistoryRecord(
                        projectId = targetProject.id,
                        projectName = targetProject.name,
                        packageName = analysis?.packageName ?: meta.packageName,
                        versionName = analysis?.versionName ?: meta.versionName,
                        versionCode = analysis?.versionCode ?: meta.versionCode,
                        buildMode = BuildMode.LOCAL,
                        buildVariant = variant,
                        status = "SUCCESS",
                        apkFilePath = apkFile.absolutePath,
                        apkFileName = apkFile.name,
                        apkSizeBytes = apkFile.length(),
                        logText = report.logs.joinToString("\n"),
                        durationMs = durationMs
                    ),
                    secrets
                )
                _statusBanner.value = "Local APK compiled: ${apkFile.name}"
            } else {
                _buildErrorInput.value = report.errors.joinToString("\n")
                val firstErr = report.structuredErrors.firstOrNull()
                buildHistoryRepo.recordBuild(
                    BuildHistoryRecord(
                        projectId = targetProject.id,
                        projectName = targetProject.name,
                        packageName = meta.packageName,
                        versionName = meta.versionName,
                        versionCode = meta.versionCode,
                        buildMode = BuildMode.LOCAL,
                        buildVariant = variant,
                        status = "FAILED",
                        errorSummary = report.errors.firstOrNull() ?: "Local build failed",
                        primaryErrorFile = firstErr?.filePath,
                        primaryErrorLine = firstErr?.lineNumber,
                        logText = report.logs.joinToString("\n"),
                        durationMs = durationMs
                    ),
                    secrets
                )
                _statusBanner.value = report.errors.firstOrNull() ?: "Local APK compilation failed."
            }
            _isLocalBuilding.value = false
        }
    }

    // --- GitHub Cloud Builder ---
    fun loadGitHubRepos() {
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB) ?: return@launch
            gitHubRepo.listRepositories(token)
                .onSuccess { list -> _repos.value = list }
                .onFailure { err -> _statusBanner.value = err.message }
        }
    }

    fun selectRepository(repo: GitHubRepoSummary) {
        _selectedRepo.value = repo
        _repoCurrentPath.value = ""
        browseRepoPath("")
        refreshWorkflowRuns()
    }

    fun browseRepoPath(path: String) {
        val repo = _selectedRepo.value ?: return
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB) ?: return@launch
            gitHubRepo.listRepoContents(token, repo.owner, repo.name, path)
                .onSuccess { entries ->
                    _repoCurrentPath.value = path
                    _repoEntries.value = entries
                }
                .onFailure { err -> _statusBanner.value = err.message }
        }
    }

    private fun appendBuildLog(line: String) {
        _buildStageLogs.update { (it + line).takeLast(180) }
    }

    fun createRepoAndUploadActiveProject(repoName: String, isPrivate: Boolean) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB)
            if (token.isNullOrBlank()) {
                _statusBanner.value = "Connect your GitHub Personal Access Token in Settings first."
                return@launch
            }
            _buildStageLogs.value = emptyList()
            appendBuildLog("[1/5] Creating GitHub repository '$repoName'...")
            _uploadProgress.value = "Creating repository $repoName..."
            gitHubRepo.createRepository(
                token = token,
                name = repoName.trim().ifBlank { "droidforge-app" },
                description = "Built with DroidForge Android APK Compiler",
                isPrivate = isPrivate
            ).onSuccess { repo ->
                _selectedRepo.value = repo
                _repos.update { listOf(repo) + it }
                uploadProjectToSelectedRepo(project, skipLocalGate = false)
            }.onFailure { err ->
                _uploadProgress.value = null
                appendBuildLog("[ERROR] Repo creation failed: ${err.message}")
                _statusBanner.value = err.message ?: "Failed to create repository."
            }
        }
    }

    fun uploadProjectToSelectedRepo(project: ImportedProject, skipLocalGate: Boolean = false) {
        val repo = _selectedRepo.value ?: return
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB)
            if (token.isNullOrBlank()) {
                _statusBanner.value = "Connect GitHub token in Settings first."
                return@launch
            }

            _compiledApkFile.value = null
            _activeBuildJobs.value = emptyList()
            _buildStageLogs.value = emptyList()
            _structuredBuildErrors.value = emptyList()

            appendBuildLog("[1/5] Running local pre-compile diagnostics...")
            val report = LocalBuildCompiler.runPreCompileCheck(project)
            _localCompileReport.value = report
            _structuredBuildErrors.value = report.structuredErrors
            report.logs.forEach { appendBuildLog(it) }
            if (!report.passed && !skipLocalGate) {
                _buildErrorInput.value = report.errors.joinToString("\n")
                _statusBanner.value = "Pre-compile found ${report.errors.size} error(s). Fix with AI or tap 'Build on Cloud Anyway'."
                return@launch
            }

            val variant = buildVariant.value
            val targetProject = if (project.type == ProjectType.WEB_HTML) {
                appendBuildLog("[2/5] Packaging HTML/Web project into Android Gradle APK scaffold...")
                val wrappedRes = WebsiteApkGenerator.wrapHtmlProjectAsAndroid(getApplication(), project)
                if (wrappedRes.isFailure) {
                    appendBuildLog("[ERROR] Failed to wrap HTML project: ${wrappedRes.exceptionOrNull()?.message}")
                    _statusBanner.value = wrappedRes.exceptionOrNull()?.message ?: "HTML wrapping failed."
                    return@launch
                }
                val wrapped = wrappedRes.getOrThrow()
                _activeProject.value = wrapped
                _savedProjects.value = ProjectImporter.listSavedProjects(getApplication())
                wrapped
            } else {
                appendBuildLog("[2/5] Preparing ${project.type.badge} (${variant.label}) workflow...")
                project
            }

            val rootDir = File(targetProject.rootDirPath)
            val workflowFile = File(rootDir, ".github/workflows/droidforge-build.yml")
            workflowFile.parentFile?.mkdirs()
            workflowFile.writeText(WebsiteApkGenerator.buildWorkflowYaml(targetProject.type, variant))

            appendBuildLog("[3/5] Committing source tree to ${repo.fullName} (${repo.defaultBranch})...")
            gitHubRepo.pushProjectAtomicCommit(
                token = token,
                owner = repo.owner,
                repo = repo.name,
                branch = repo.defaultBranch,
                rootDir = rootDir
            ) { current, total, file ->
                _uploadProgress.value = "Packaging commit $current/$total: $file"
            }.onSuccess { count ->
                _uploadProgress.value = null
                appendBuildLog("[OK] Committed $count files in a single atomic push.")
                appendBuildLog("[4/5] Starting GitHub Actions (${variant.label}) APK compiler...")
                browseRepoPath("")
                startBuildPolling(triggerDispatchFallback = true, buildProject = targetProject, variant = variant)
            }.onFailure { err ->
                _uploadProgress.value = null
                appendBuildLog("[ERROR] Git commit failed: ${err.message}")
                _statusBanner.value = err.message ?: "Upload failed."
            }
        }
    }

    fun triggerWorkflowBuild() {
        val repo = _selectedRepo.value ?: return
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB) ?: return@launch
            _compiledApkFile.value = null
            appendBuildLog("[BUILD] Dispatching GitHub Actions APK compile on ${repo.fullName}...")
            gitHubRepo.triggerWorkflow(
                token = token,
                owner = repo.owner,
                repo = repo.name,
                workflowFile = "droidforge-build.yml",
                ref = repo.defaultBranch
            ).onSuccess {
                startBuildPolling(triggerDispatchFallback = false, buildProject = _activeProject.value, variant = buildVariant.value)
            }.onFailure { err ->
                appendBuildLog("[ERROR] Workflow dispatch failed: ${err.message}")
                _statusBanner.value = err.message ?: "Could not trigger workflow."
            }
        }
    }

    fun cancelBuildPolling() {
        buildPollingJob?.cancel()
        _isBuildPolling.value = false
    }

    private fun startBuildPolling(
        triggerDispatchFallback: Boolean,
        buildProject: ImportedProject?,
        variant: BuildVariant
    ) {
        val repo = _selectedRepo.value ?: return
        buildPollingJob?.cancel()
        buildPollingJob = viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            val token = keyManager.getApiKey(ApiProvider.GITHUB) ?: return@launch
            val secrets = keyManager.getAllActiveSecrets()
            _isBuildPolling.value = true
            var dispatchTriggered = !triggerDispatchFallback
            var lastLoggedStepState = ""

            delay(2500L)

            for (attempt in 1..60) {
                if (!isActive) break
                val runsRes = gitHubRepo.listWorkflowRuns(token, repo.owner, repo.name)
                val runs = runsRes.getOrNull().orEmpty()
                _workflowRuns.value = runs

                val latestRun = runs.firstOrNull()
                if (latestRun == null && !dispatchTriggered && attempt >= 2) {
                    dispatchTriggered = true
                    gitHubRepo.triggerWorkflow(token, repo.owner, repo.name, "droidforge-build.yml", repo.defaultBranch)
                }

                if (latestRun != null) {
                    val jobsRes = gitHubRepo.getWorkflowRunJobs(token, repo.owner, repo.name, latestRun.id)
                    val jobs = jobsRes.getOrNull().orEmpty()
                    _activeBuildJobs.value = jobs

                    val currentStepSummary = jobs.flatMap { it.steps }
                        .filter { it.status == "in_progress" || it.conclusion == "failure" }
                        .joinToString(" | ") { "${it.name}:${it.conclusion ?: it.status}" }
                    if (currentStepSummary.isNotBlank() && currentStepSummary != lastLoggedStepState) {
                        lastLoggedStepState = currentStepSummary
                        appendBuildLog("[CLOUD] $currentStepSummary")
                    }

                    if (latestRun.status == "completed") {
                        _isBuildPolling.value = false
                        val durationMs = System.currentTimeMillis() - startMs
                        val projMeta = buildProject?.let { ProjectImporter.extractProjectBuildMetadata(it) }

                        if (latestRun.conclusion == "success") {
                            appendBuildLog("[5/5] Compilation succeeded! Downloading compiled .APK artifact...")
                            val artifacts = gitHubRepo.getRunArtifacts(token, repo.owner, repo.name, latestRun.id)
                                .getOrNull().orEmpty()
                            _runArtifacts.value = artifacts
                            val apkArtifact = artifacts.firstOrNull()
                            if (apkArtifact != null) {
                                val apkFile = downloadArtifactInternal(token, apkArtifact)
                                if (apkFile != null) {
                                    val analysis = runCatching {
                                        ApkAnalyzer.analyzeLocalApk(getApplication(), apkFile, apkFile.name)
                                    }.getOrNull()
                                    buildHistoryRepo.recordBuild(
                                        BuildHistoryRecord(
                                            projectId = buildProject?.id ?: repo.fullName,
                                            projectName = buildProject?.name ?: repo.name,
                                            packageName = analysis?.packageName ?: projMeta?.packageName ?: repo.fullName,
                                            versionName = analysis?.versionName ?: projMeta?.versionName ?: "1.0",
                                            versionCode = analysis?.versionCode ?: projMeta?.versionCode ?: 1L,
                                            buildMode = BuildMode.CLOUD,
                                            buildVariant = variant,
                                            status = "SUCCESS",
                                            apkFilePath = apkFile.absolutePath,
                                            apkFileName = apkFile.name,
                                            apkSizeBytes = apkFile.length(),
                                            logText = _buildStageLogs.value.joinToString("\n"),
                                            durationMs = durationMs
                                        ),
                                        secrets
                                    )
                                }
                            } else {
                                appendBuildLog("[WARN] Build succeeded but no .apk artifact archive was attached.")
                            }
                        } else {
                            appendBuildLog("[FAILED] Cloud build finished with '${latestRun.conclusion}'. Fetching compiler error logs...")
                            gitHubRepo.getFailedJobLogSnippet(token, repo.owner, repo.name, latestRun.id)
                                .onSuccess { rawLogs ->
                                    val safeLogs = SecretRedactor.redact(rawLogs, secrets)
                                    _buildErrorInput.value = safeLogs
                                    val parsed = ErrorLogParser.parseErrors(safeLogs, buildProject?.rootDirPath)
                                    _structuredBuildErrors.value = parsed
                                    val firstErr = parsed.firstOrNull()
                                    appendBuildLog("[LOGS] Compiler failure log loaded (${parsed.size} parsed error(s)).")

                                    buildHistoryRepo.recordBuild(
                                        BuildHistoryRecord(
                                            projectId = buildProject?.id ?: repo.fullName,
                                            projectName = buildProject?.name ?: repo.name,
                                            packageName = projMeta?.packageName ?: repo.fullName,
                                            versionName = projMeta?.versionName ?: "1.0",
                                            versionCode = projMeta?.versionCode ?: 1L,
                                            buildMode = BuildMode.CLOUD,
                                            buildVariant = variant,
                                            status = "FAILED",
                                            errorSummary = firstErr?.message ?: "Cloud build ${latestRun.conclusion}",
                                            primaryErrorFile = firstErr?.filePath,
                                            primaryErrorLine = firstErr?.lineNumber,
                                            logText = (_buildStageLogs.value + safeLogs).joinToString("\n"),
                                            durationMs = durationMs
                                        ),
                                        secrets
                                    )
                                }
                        }
                        break
                    }
                }
                delay(4000L)
            }
            _isBuildPolling.value = false
        }
    }

    fun downloadArtifactApk(artifact: GitHubArtifact) {
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB) ?: return@launch
            downloadArtifactInternal(token, artifact)
        }
    }

    private suspend fun downloadArtifactInternal(token: String, artifact: GitHubArtifact): File? {
        val outDir = File(getApplication<Application>().filesDir, "built_apks")
        return gitHubRepo.downloadAndExtractApkArtifact(
            token = token,
            downloadUrl = artifact.downloadUrl,
            destDir = outDir
        ).onSuccess { apkFile ->
            _compiledApkFile.value = apkFile
            runCatching {
                val analysis = ApkAnalyzer.analyzeLocalApk(getApplication(), apkFile, apkFile.name)
                _apkAnalysis.value = analysis
            }
            appendBuildLog("[SUCCESS] Compiled APK ready: ${apkFile.name} (${apkFile.length() / 1024} KB)")
            _statusBanner.value = "APK compiled and downloaded: ${apkFile.name}"
        }.onFailure { err ->
            appendBuildLog("[ERROR] Failed to download APK artifact: ${err.message}")
            _statusBanner.value = err.message ?: "Artifact download failed."
        }.getOrNull()
    }

    fun exportApkFileToUri(sourceApk: File, destUri: Uri) {
        viewModelScope.launch {
            runCatching {
                require(sourceApk.exists()) { "APK file no longer exists on disk." }
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    sourceApk.inputStream().use { it.copyTo(out) }
                } ?: error("Cannot write APK to selected location.")
            }.onSuccess {
                _statusBanner.value = "Saved ${sourceApk.name}!"
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Failed to save APK."
            }
        }
    }

    fun exportCompiledApkToUri(destUri: Uri) {
        val apk = _compiledApkFile.value ?: return
        exportApkFileToUri(apk, destUri)
    }

    fun renameCompiledApk(newName: String) {
        val current = _compiledApkFile.value ?: return
        viewModelScope.launch {
            val clean = newName.trim().removeSuffix(".apk").replace(Regex("[^a-zA-Z0-9._-]"), "_")
            if (clean.isBlank()) {
                _statusBanner.value = "Enter a valid APK filename."
                return@launch
            }
            val dest = File(current.parentFile, "$clean.apk")
            if (dest.exists()) {
                _statusBanner.value = "${dest.name} already exists."
                return@launch
            }
            if (current.renameTo(dest)) {
                _compiledApkFile.value = dest
                _statusBanner.value = "Renamed APK to ${dest.name}"
            } else {
                _statusBanner.value = "Could not rename APK file."
            }
        }
    }

    fun renameHistoryApk(record: BuildHistoryRecord, newName: String) {
        val path = record.apkFilePath ?: return
        viewModelScope.launch {
            val src = File(path)
            if (!src.exists()) {
                _statusBanner.value = "APK file not found on disk."
                return@launch
            }
            val clean = newName.trim().removeSuffix(".apk").replace(Regex("[^a-zA-Z0-9._-]"), "_")
            if (clean.isBlank()) {
                _statusBanner.value = "Enter a valid APK filename."
                return@launch
            }
            val dest = File(src.parentFile, "$clean.apk")
            if (dest.exists()) {
                _statusBanner.value = "${dest.name} already exists."
                return@launch
            }
            if (src.renameTo(dest)) {
                buildHistoryRepo.updateBuildApkMeta(record, dest.absolutePath, dest.name)
                if (_compiledApkFile.value?.absolutePath == src.absolutePath) {
                    _compiledApkFile.value = dest
                }
                _statusBanner.value = "Renamed APK to ${dest.name}"
            } else {
                _statusBanner.value = "Could not rename APK file."
            }
        }
    }

    fun deleteBuildHistoryRecord(record: BuildHistoryRecord) {
        viewModelScope.launch {
            buildHistoryRepo.deleteBuild(record.id)
            _statusBanner.value = "Removed build record."
        }
    }

    fun refreshWorkflowRuns() {
        val repo = _selectedRepo.value ?: return
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB) ?: return@launch
            gitHubRepo.listWorkflowRuns(token, repo.owner, repo.name)
                .onSuccess { runs ->
                    _workflowRuns.value = runs
                    val latest = runs.firstOrNull()
                    if (latest != null) {
                        gitHubRepo.getWorkflowRunJobs(token, repo.owner, repo.name, latest.id)
                            .onSuccess { _activeBuildJobs.value = it }
                    }
                    val latestCompleted = runs.firstOrNull { it.conclusion == "success" }
                    if (latestCompleted != null) {
                        gitHubRepo.getRunArtifacts(token, repo.owner, repo.name, latestCompleted.id)
                            .onSuccess { _runArtifacts.value = it }
                    }
                }
                .onFailure { err -> _statusBanner.value = err.message }
        }
    }

    fun loadFailureLogsFromRun(runId: Long) {
        val repo = _selectedRepo.value ?: return
        viewModelScope.launch {
            val token = keyManager.getApiKey(ApiProvider.GITHUB) ?: return@launch
            val secrets = keyManager.getAllActiveSecrets()
            _isAiAnalyzing.value = true
            gitHubRepo.getFailedJobLogSnippet(token, repo.owner, repo.name, runId)
                .onSuccess { logs ->
                    val safe = SecretRedactor.redact(logs, secrets)
                    _buildErrorInput.value = safe
                    _structuredBuildErrors.value = ErrorLogParser.parseErrors(safe, _activeProject.value?.rootDirPath)
                    _isAiAnalyzing.value = false
                    analyzeBuildError(safe)
                }
                .onFailure { err ->
                    _isAiAnalyzing.value = false
                    _statusBanner.value = err.message ?: "Unable to fetch workflow logs."
                }
        }
    }

    fun updateBuildErrorInput(text: String) {
        _buildErrorInput.value = text
        _structuredBuildErrors.value = ErrorLogParser.parseErrors(text, _activeProject.value?.rootDirPath)
    }

    fun analyzeBuildError(errorText: String, targetPath: String? = null) {
        viewModelScope.launch {
            val cleanError = errorText.trim()
            if (cleanError.isEmpty()) {
                _statusBanner.value = "Paste or fetch a build error log first."
                return@launch
            }
            val engine = selectedEngine.value
            val provider = if (engine == AiEngine.GEMINI) ApiProvider.GEMINI else ApiProvider.GROQ
            val apiKey = keyManager.getApiKey(provider)
            if (apiKey.isNullOrBlank()) {
                _statusBanner.value = "Configure your ${engine.label} API key in Settings -> API Settings to use AI Diagnosis."
                return@launch
            }

            _isAiAnalyzing.value = true
            val project = _activeProject.value
            val inferredPath = targetPath
                ?: _structuredBuildErrors.value.firstOrNull()?.filePath
                ?: inferFileFromError(cleanError, project)
            val sourceCode = if (project != null && inferredPath != null) {
                ProjectImporter.readFileText(project.rootDirPath, inferredPath)
            } else {
                null
            }
            val model = if (engine == AiEngine.GEMINI) verifiedGeminiModel else verifiedGroqModel

            aiRepo.analyzeAndFixError(
                engine = engine,
                apiKey = apiKey,
                preferredModel = model,
                errorLog = cleanError,
                filePath = inferredPath,
                sourceCode = sourceCode
            ).onSuccess { analysis ->
                _aiErrorAnalysis.value = analysis
                _isAiAnalyzing.value = false
            }.onFailure { err ->
                _isAiAnalyzing.value = false
                _statusBanner.value = err.message ?: "AI analysis failed."
            }
        }
    }

    fun analyzeOpenCodeFile(filePath: String, code: String, prompt: String) {
        viewModelScope.launch {
            val engine = selectedEngine.value
            val provider = if (engine == AiEngine.GEMINI) ApiProvider.GEMINI else ApiProvider.GROQ
            val apiKey = keyManager.getApiKey(provider)
            if (apiKey.isNullOrBlank()) {
                _statusBanner.value = "Add your ${engine.label} API key in Settings to use AI Code Assistant."
                return@launch
            }

            _isAiReviewingCode.value = true
            val model = if (engine == AiEngine.GEMINI) verifiedGeminiModel else verifiedGroqModel
            aiRepo.analyzeCodeFile(
                engine = engine,
                apiKey = apiKey,
                preferredModel = model,
                filePath = filePath,
                sourceCode = code,
                questionOrTask = prompt
            ).onSuccess { review ->
                _aiCodeReview.value = review
                _isAiReviewingCode.value = false
            }.onFailure { err ->
                _isAiReviewingCode.value = false
                _statusBanner.value = err.message ?: "AI code review failed."
            }
        }
    }

    fun clearAiCodeReview() {
        _aiCodeReview.value = null
    }

    fun applyAndVerifyAiFix() {
        val analysis = _aiErrorAnalysis.value ?: return
        val corrected = analysis.correctedCode
        val targetPath = analysis.suggestedTargetFile
        val project = _activeProject.value

        if (corrected.isNullOrBlank() || targetPath.isNullOrBlank()) {
            _statusBanner.value = "No target file patch available to auto-apply. Follow the manual fix steps above."
            return
        }

        viewModelScope.launch {
            var appliedLocally = false
            var verificationMsg = ""

            if (project != null) {
                val writeRes = ProjectImporter.writeFileText(project.rootDirPath, targetPath, corrected)
                if (writeRes.isSuccess) {
                    appliedLocally = true
                    val refreshed = ProjectImporter.inspectProjectDirectory(File(project.rootDirPath), project.name)
                    _activeProject.value = refreshed
                    if (_liveHtmlProject.value?.id == project.id) {
                        _liveHtmlProject.value = refreshed
                    }
                    val report = LocalBuildCompiler.runPreCompileCheck(refreshed)
                    _localCompileReport.value = report
                    _structuredBuildErrors.value = report.structuredErrors
                    _projectScanIssues.value = report.errors
                    verificationMsg = if (report.passed) {
                        "Patch written to $targetPath and passed local static validation. Ready to rebuild."
                    } else {
                        "Patch written to $targetPath, ${report.errors.size} issue(s) remain: ${report.errors.first()}"
                    }
                } else {
                    verificationMsg = "Failed writing local file: ${writeRes.exceptionOrNull()?.message}"
                }
            }

            val repo = _selectedRepo.value
            val token = keyManager.getApiKey(ApiProvider.GITHUB)
            var remoteVerified = false
            if (repo != null && !token.isNullOrBlank() && buildMode.value == BuildMode.CLOUD) {
                val pushRes = gitHubRepo.putFileContent(
                    token = token,
                    owner = repo.owner,
                    repo = repo.name,
                    path = targetPath,
                    bytes = corrected.toByteArray(Charsets.UTF_8),
                    commitMessage = "DroidForge AI fix for $targetPath",
                    branch = repo.defaultBranch
                )
                if (pushRes.isSuccess) {
                    appliedLocally = true
                    val trig = gitHubRepo.triggerWorkflow(
                        token = token,
                        owner = repo.owner,
                        repo = repo.name,
                        ref = repo.defaultBranch
                    )
                    if (trig.isSuccess) {
                        remoteVerified = true
                        verificationMsg = "Committed fix to ${repo.fullName}/$targetPath and triggered GitHub Actions re-build."
                        refreshWorkflowRuns()
                    }
                }
            }

            val fullyVerified = appliedLocally &&
                (_projectScanIssues.value.isEmpty() || remoteVerified) &&
                !verificationMsg.contains("Failed", ignoreCase = true)

            _aiErrorAnalysis.value = analysis.copy(
                isApplied = appliedLocally,
                isVerified = fullyVerified,
                verificationNote = verificationMsg.ifBlank { "Unable to apply patch automatically." }
            )
        }
    }

    private fun inferFileFromError(error: String, project: ImportedProject?): String? {
        if (project == null) return null
        return project.files
            .firstOrNull { !it.isDirectory && error.contains(it.name, ignoreCase = true) }
            ?.relativePath
    }
}
