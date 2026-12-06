package com.example.domain

import android.content.Context
import com.example.data.model.BuildVariant
import com.example.data.model.ImportedProject
import com.example.data.model.ProjectType
import com.example.data.model.WebsiteApkConfig
import com.example.data.remote.NetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

data class WebsiteProbeResult(
    val finalUrl: String,
    val statusCode: Int,
    val pageTitle: String?
)

object WebsiteApkGenerator {

    suspend fun probeWebsite(rawUrl: String): Result<WebsiteProbeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = normalizeUrl(rawUrl)
            val req = Request.Builder()
                .url(normalized)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) DroidForge/1.0")
                .get()
                .build()
            NetworkClient.httpClient.newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty().take(32_000)
                val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(html)
                val title = titleMatch?.groupValues?.getOrNull(1)
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                WebsiteProbeResult(
                    finalUrl = resp.request.url.toString(),
                    statusCode = resp.code,
                    pageTitle = title
                )
            }
        }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    suspend fun generateWebsiteApkProject(
        context: Context,
        config: WebsiteApkConfig
    ): Result<ImportedProject> = withContext(Dispatchers.IO) {
        runCatching {
            val url = normalizeUrl(config.url)
            val appName = config.appName.trim().ifBlank { "WebApp" }
            val pkg = sanitizePackageName(config.packageName)
            val slug = appName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "webapp" }
            val projectDir = File(context.filesDir, "projects/${slug}_${System.currentTimeMillis()}").apply { mkdirs() }

            writeGradleScaffold(
                projectDir = projectDir,
                appName = appName,
                packageName = pkg,
                mainActivitySource = buildWebUrlMainActivity(
                    packageName = pkg,
                    targetUrl = url,
                    enableJs = config.enableJavaScript,
                    enableDom = config.enableDomStorage,
                    offlineFallback = config.offlineFallback
                )
            )
            ProjectImporter.inspectProjectDirectory(projectDir, appName)
        }
    }

    suspend fun wrapHtmlProjectAsAndroid(
        context: Context,
        htmlProject: ImportedProject
    ): Result<ImportedProject> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = htmlProject.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "htmlapp" }
            val pkg = "com.droidforge.$slug"
            val projectDir = File(context.filesDir, "projects/${slug}_apk_${System.currentTimeMillis()}").apply { mkdirs() }
            val entry = htmlProject.entryHtmlRelativePath ?: "index.html"

            writeGradleScaffold(
                projectDir = projectDir,
                appName = htmlProject.name,
                packageName = pkg,
                mainActivitySource = buildLocalAssetsMainActivity(pkg, entry)
            )

            // Copy all HTML/web files into app/src/main/assets/www/
            val assetsWww = File(projectDir, "app/src/main/assets/www").apply { mkdirs() }
            val srcRoot = File(htmlProject.rootDirPath)
            srcRoot.walkTopDown().filter { it.isFile }.forEach { f ->
                val rel = f.relativeTo(srcRoot).path
                val dest = File(assetsWww, rel)
                dest.parentFile?.mkdirs()
                f.copyTo(dest, overwrite = true)
            }

            ProjectImporter.inspectProjectDirectory(projectDir, "${htmlProject.name}_Android")
        }
    }

    fun buildWorkflowYaml(
        projectType: ProjectType,
        variant: BuildVariant = BuildVariant.DEBUG
    ): String = when (projectType) {
        ProjectType.FLUTTER -> {
            val flutterFlag = if (variant == BuildVariant.RELEASE) "--release" else "--debug"
            val artifactName = if (variant == BuildVariant.RELEASE) "droidforge-release-apk" else "droidforge-debug-apk"
            """
            name: DroidForge Flutter APK Build (${variant.label})

            on:
              workflow_dispatch:
              push:
                branches: [ "main", "master" ]

            jobs:
              build-apk:
                runs-on: ubuntu-latest
                steps:
                  - name: Checkout Source
                    uses: actions/checkout@v4
                  - name: Setup Java 17
                    uses: actions/setup-java@v4
                    with:
                      distribution: temurin
                      java-version: '17'
                  - name: Configure Android SDK
                    run: |
                      SDK_DIR="${'$'}{ANDROID_HOME:-${'$'}{ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
                      echo "sdk.dir=${'$'}SDK_DIR" > android/local.properties 2>/dev/null || echo "sdk.dir=${'$'}SDK_DIR" > local.properties
                      echo "ANDROID_HOME=${'$'}SDK_DIR" >> "${'$'}GITHUB_ENV"
                      echo "ANDROID_SDK_ROOT=${'$'}SDK_DIR" >> "${'$'}GITHUB_ENV"
                      SDKMANAGER="${'$'}SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
                      if [ -x "${'$'}SDKMANAGER" ]; then
                        yes | "${'$'}SDKMANAGER" --licenses >/dev/null 2>&1 || true
                      fi
                  - name: Setup Flutter
                    uses: subosito/flutter-action@v2
                    with:
                      channel: stable
                  - name: Install Dependencies
                    run: flutter pub get
                  - name: Build ${variant.label} APK
                    run: flutter build apk $flutterFlag
                  - name: Upload Compiled APK
                    uses: actions/upload-artifact@v4
                    with:
                      name: $artifactName
                      path: build/app/outputs/flutter-apk/*.apk
                      if-no-files-found: error
            """.trimIndent()
        }

        else -> {
            val task = variant.gradleTask
            val outDir = if (variant == BuildVariant.RELEASE) "release" else "debug"
            val artifactName = if (variant == BuildVariant.RELEASE) "droidforge-release-apk" else "droidforge-debug-apk"
            """
            name: DroidForge Android APK Build (${variant.label})

            on:
              workflow_dispatch:
              push:
                branches: [ "main", "master" ]

            jobs:
              build-apk:
                runs-on: ubuntu-latest
                steps:
                  - name: Checkout Source
                    uses: actions/checkout@v4
                  - name: Setup JDK 17
                    uses: actions/setup-java@v4
                    with:
                      distribution: temurin
                      java-version: '17'
                  - name: Configure Android SDK
                    run: |
                      SDK_DIR="${'$'}{ANDROID_HOME:-${'$'}{ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
                      if [ ! -d "${'$'}SDK_DIR" ]; then
                        echo "ERROR: Android SDK directory not found at ${'$'}SDK_DIR"
                        exit 1
                      fi
                      echo "sdk.dir=${'$'}SDK_DIR" > local.properties
                      echo "ANDROID_HOME=${'$'}SDK_DIR" >> "${'$'}GITHUB_ENV"
                      echo "ANDROID_SDK_ROOT=${'$'}SDK_DIR" >> "${'$'}GITHUB_ENV"
                      SDKMANAGER="${'$'}SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
                      if [ -x "${'$'}SDKMANAGER" ]; then
                        yes | "${'$'}SDKMANAGER" --licenses >/dev/null 2>&1 || true
                        if [ ! -d "${'$'}SDK_DIR/platforms/android-35" ]; then
                          yes | "${'$'}SDKMANAGER" "platforms;android-35" "build-tools;35.0.0" >/dev/null 2>&1 || true
                        fi
                      fi
                      echo "Configured Android SDK at ${'$'}SDK_DIR"
                  - name: Setup Gradle
                    uses: gradle/actions/setup-gradle@v4
                    with:
                      gradle-version: '8.10.2'
                  - name: Compile & Build ${variant.label} APK
                    run: |
                      if [ -f "./gradlew" ]; then
                        chmod +x ./gradlew
                        ./gradlew $task --no-daemon --stacktrace
                      else
                        gradle $task --no-daemon --stacktrace
                      fi
                  - name: Verify APK Artifact
                    run: ls -lh app/build/outputs/apk/$outDir/*.apk
                  - name: Upload Compiled APK
                    uses: actions/upload-artifact@v4
                    with:
                      name: $artifactName
                      path: app/build/outputs/apk/$outDir/*.apk
                      if-no-files-found: error
            """.trimIndent()
        }
    }

    private fun writeGradleScaffold(
        projectDir: File,
        appName: String,
        packageName: String,
        mainActivitySource: String
    ) {
        val wrapperDir = File(projectDir, "gradle/wrapper").apply { mkdirs() }
        File(wrapperDir, "gradle-wrapper.properties").writeText(
            """
            distributionBase=GRADLE_USER_HOME
            distributionPath=wrapper/dists
            distributionUrl=https\://services.gradle.org/distributions/gradle-8.10.2-bin.zip
            networkTimeout=10000
            validateDistributionUrl=true
            zipStoreBase=GRADLE_USER_HOME
            zipStorePath=wrapper/dists
            """.trimIndent()
        )
        File(projectDir, "settings.gradle.kts").writeText(
            """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "${appName.replace("\"", "")}"
            include(":app")
            """.trimIndent()
        )

        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins {
                id("com.android.application") version "8.7.3" apply false
                id("org.jetbrains.kotlin.android") version "2.0.21" apply false
            }
            """.trimIndent()
        )

        File(projectDir, "gradle.properties").writeText(
            """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            kotlin.code.style=official
            """.trimIndent()
        )

        val appDir = File(projectDir, "app").apply { mkdirs() }
        File(appDir, "build.gradle.kts").writeText(
            """
            plugins {
                id("com.android.application")
                id("org.jetbrains.kotlin.android")
            }

            android {
                namespace = "$packageName"
                compileSdk = 35

                defaultConfig {
                    applicationId = "$packageName"
                    minSdk = 24
                    targetSdk = 35
                    versionCode = 1
                    versionName = "1.0"
                }

                buildTypes {
                    release {
                        isMinifyEnabled = false
                    }
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                kotlinOptions {
                    jvmTarget = "17"
                }
            }

            dependencies {
                implementation("androidx.core:core-ktx:1.15.0")
                implementation("androidx.appcompat:appcompat:1.7.0")
                implementation("androidx.activity:activity-ktx:1.9.3")
            }
            """.trimIndent()
        )

        val manifestDir = File(appDir, "src/main").apply { mkdirs() }
        File(manifestDir, "AndroidManifest.xml").writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-permission android:name="android.permission.INTERNET" />
                <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

                <application
                    android:allowBackup="true"
                    android:label="@string/app_name"
                    android:supportsRtl="true"
                    android:usesCleartextTraffic="true"
                    android:theme="@style/Theme.AppCompat.DayNight.NoActionBar">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true"
                        android:configChanges="orientation|screenSize|keyboardHidden">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
            """.trimIndent()
        )

        val resValues = File(manifestDir, "res/values").apply { mkdirs() }
        File(resValues, "strings.xml").writeText(
            """
            <resources>
                <string name="app_name">${appName.replace("<", "").replace(">", "")}</string>
            </resources>
            """.trimIndent()
        )

        val javaPkgDir = File(manifestDir, "java/${packageName.replace('.', '/')}").apply { mkdirs() }
        File(javaPkgDir, "MainActivity.kt").writeText(mainActivitySource)

        val workflowDir = File(projectDir, ".github/workflows").apply { mkdirs() }
        File(workflowDir, "droidforge-build.yml").writeText(buildWorkflowYaml(ProjectType.ANDROID_GRADLE))
    }

    private fun buildWebUrlMainActivity(
        packageName: String,
        targetUrl: String,
        enableJs: Boolean,
        enableDom: Boolean,
        offlineFallback: Boolean
    ): String = """
        package $packageName

        import android.annotation.SuppressLint
        import android.os.Bundle
        import android.webkit.WebResourceError
        import android.webkit.WebResourceRequest
        import android.webkit.WebView
        import android.webkit.WebViewClient
        import androidx.activity.OnBackPressedCallback
        import androidx.appcompat.app.AppCompatActivity

        class MainActivity : AppCompatActivity() {
            private lateinit var webView: WebView

            @SuppressLint("SetJavaScriptEnabled")
            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                webView = WebView(this).apply {
                    settings.javaScriptEnabled = $enableJs
                    settings.domStorageEnabled = $enableDom
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if ($offlineFallback && request?.isForMainFrame == true) {
                                view?.loadDataWithBaseURL(
                                    null,
                                    "<html><body style='background:#0B111C;color:#F1F5F9;font-family:sans-serif;padding:32px;text-align:center'><h2>Connection Unavailable</h2><p>Unable to load $targetUrl</p><button onclick=\"location.href='$targetUrl'\" style='padding:12px 24px;background:#38BDF8;border:none;border-radius:8px;font-weight:bold'>Retry</button></body></html>",
                                    "text/html",
                                    "utf-8",
                                    null
                                )
                            }
                        }
                    }
                }
                setContentView(webView)
                webView.loadUrl("$targetUrl")

                onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        if (webView.canGoBack()) webView.goBack() else finish()
                    }
                })
            }
        }
    """.trimIndent()

    private fun buildLocalAssetsMainActivity(packageName: String, entryPath: String): String = """
        package $packageName

        import android.annotation.SuppressLint
        import android.os.Bundle
        import android.webkit.WebView
        import android.webkit.WebViewClient
        import androidx.activity.OnBackPressedCallback
        import androidx.appcompat.app.AppCompatActivity

        class MainActivity : AppCompatActivity() {
            private lateinit var webView: WebView

            @SuppressLint("SetJavaScriptEnabled")
            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                webView = WebView(this).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    webViewClient = WebViewClient()
                }
                setContentView(webView)
                webView.loadUrl("file:///android_asset/www/${entryPath.trimStart('/')}")

                onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        if (webView.canGoBack()) webView.goBack() else finish()
                    }
                })
            }
        }
    """.trimIndent()

    fun sanitizePackageName(raw: String): String {
        val parts = raw.lowercase()
            .split('.')
            .map { it.replace(Regex("[^a-z0-9_]"), "") }
            .filter { it.isNotBlank() }
        return if (parts.size >= 2) {
            parts.joinToString(".") { p -> if (p.first().isDigit()) "app_$p" else p }
        } else {
            "com.droidforge.${parts.firstOrNull() ?: "webapp"}"
        }
    }
}
