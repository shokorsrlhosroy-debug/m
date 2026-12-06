package com.example.domain

import android.content.Context
import com.example.data.model.BuildVariant
import com.example.data.model.ImportedProject
import com.example.data.model.NewProjectConfig
import com.example.data.model.NewProjectTemplate
import com.example.data.model.ProjectType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AndroidProjectGenerator {

    suspend fun createProject(
        context: Context,
        config: NewProjectConfig
    ): Result<ImportedProject> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = config.appName.trim().ifBlank { "DroidApp" }
            val pkg = WebsiteApkGenerator.sanitizePackageName(config.packageName)
            val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "droidapp" }
            val projectDir = File(context.filesDir, "projects/${slug}_${System.currentTimeMillis()}").apply { mkdirs() }

            writeCommonGradleFiles(projectDir, cleanName, config.template == NewProjectTemplate.KOTLIN_COMPOSE)
            writeAppModuleFiles(projectDir, cleanName, pkg, config)

            val workflowDir = File(projectDir, ".github/workflows").apply { mkdirs() }
            File(workflowDir, "droidforge-build.yml").writeText(
                WebsiteApkGenerator.buildWorkflowYaml(ProjectType.ANDROID_GRADLE, BuildVariant.DEBUG)
            )

            ProjectImporter.inspectProjectDirectory(projectDir, cleanName)
        }
    }

    private fun writeCommonGradleFiles(projectDir: File, appName: String, isCompose: Boolean) {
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

        val rootPlugins = when {
            isCompose -> """
                plugins {
                    id("com.android.application") version "8.7.3" apply false
                    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
                    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
                }
            """.trimIndent()
            else -> """
                plugins {
                    id("com.android.application") version "8.7.3" apply false
                    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
                }
            """.trimIndent()
        }
        File(projectDir, "build.gradle.kts").writeText(rootPlugins)

        File(projectDir, "gradle.properties").writeText(
            """
            org.gradle.jvmargs=-Xmx1536m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            kotlin.code.style=official
            """.trimIndent()
        )
    }

    private fun writeAppModuleFiles(
        projectDir: File,
        appName: String,
        pkg: String,
        config: NewProjectConfig
    ) {
        val appDir = File(projectDir, "app").apply { mkdirs() }
        val isJava = config.template == NewProjectTemplate.JAVA_VIEWS
        val isCompose = config.template == NewProjectTemplate.KOTLIN_COMPOSE

        val appBuildGradle = when (config.template) {
            NewProjectTemplate.KOTLIN_COMPOSE -> """
                plugins {
                    id("com.android.application")
                    id("org.jetbrains.kotlin.android")
                    id("org.jetbrains.kotlin.plugin.compose")
                }

                android {
                    namespace = "$pkg"
                    compileSdk = ${config.targetSdk}

                    defaultConfig {
                        applicationId = "$pkg"
                        minSdk = ${config.minSdk}
                        targetSdk = ${config.targetSdk}
                        versionCode = ${config.versionCode}
                        versionName = "${config.versionName}"
                    }

                    buildTypes {
                        release {
                            isMinifyEnabled = false
                            proguardFiles(
                                getDefaultProguardFile("proguard-android-optimize.txt"),
                                "proguard-rules.pro"
                            )
                        }
                    }
                    compileOptions {
                        sourceCompatibility = JavaVersion.VERSION_17
                        targetCompatibility = JavaVersion.VERSION_17
                    }
                    kotlinOptions {
                        jvmTarget = "17"
                    }
                    buildFeatures {
                        compose = true
                    }
                }

                dependencies {
                    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
                    implementation("androidx.core:core-ktx:1.15.0")
                    implementation("androidx.activity:activity-compose:1.9.3")
                    implementation("androidx.compose.ui:ui")
                    implementation("androidx.compose.material3:material3")
                }
            """.trimIndent()

            NewProjectTemplate.KOTLIN_VIEWS, NewProjectTemplate.WEBVIEW_APP -> """
                plugins {
                    id("com.android.application")
                    id("org.jetbrains.kotlin.android")
                }

                android {
                    namespace = "$pkg"
                    compileSdk = ${config.targetSdk}

                    defaultConfig {
                        applicationId = "$pkg"
                        minSdk = ${config.minSdk}
                        targetSdk = ${config.targetSdk}
                        versionCode = ${config.versionCode}
                        versionName = "${config.versionName}"
                    }

                    buildTypes {
                        release {
                            isMinifyEnabled = false
                            proguardFiles(
                                getDefaultProguardFile("proguard-android-optimize.txt"),
                                "proguard-rules.pro"
                            )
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
                    implementation("com.google.android.material:material:1.12.0")
                    implementation("androidx.activity:activity-ktx:1.9.3")
                }
            """.trimIndent()

            NewProjectTemplate.JAVA_VIEWS -> """
                plugins {
                    id("com.android.application")
                }

                android {
                    namespace = "$pkg"
                    compileSdk = ${config.targetSdk}

                    defaultConfig {
                        applicationId = "$pkg"
                        minSdk = ${config.minSdk}
                        targetSdk = ${config.targetSdk}
                        versionCode = ${config.versionCode}
                        versionName = "${config.versionName}"
                    }

                    buildTypes {
                        release {
                            isMinifyEnabled = false
                            proguardFiles(
                                getDefaultProguardFile("proguard-android-optimize.txt"),
                                "proguard-rules.pro"
                            )
                        }
                    }
                    compileOptions {
                        sourceCompatibility = JavaVersion.VERSION_17
                        targetCompatibility = JavaVersion.VERSION_17
                    }
                }

                dependencies {
                    implementation("androidx.appcompat:appcompat:1.7.0")
                    implementation("com.google.android.material:material:1.12.0")
                }
            """.trimIndent()
        }
        File(appDir, "build.gradle.kts").writeText(appBuildGradle)
        File(appDir, "proguard-rules.pro").writeText("# Add project specific ProGuard rules here.\n")

        val mainDir = File(appDir, "src/main").apply { mkdirs() }
        val themeName = if (isCompose) "@android:style/Theme.Material.Light.NoActionBar" else "@style/Theme.Material3.DayNight.NoActionBar"
        val internetPermBlock = if (config.template == NewProjectTemplate.WEBVIEW_APP) {
            """    <uses-permission android:name="android.permission.INTERNET" />""" + "\n"
        } else {
            ""
        }

        val manifestXml = """
            |<?xml version="1.0" encoding="utf-8"?>
            |<manifest xmlns:android="http://schemas.android.com/apk/res/android">
            |$internetPermBlock    <application
            |        android:allowBackup="true"
            |        android:label="@string/app_name"
            |        android:supportsRtl="true"
            |        android:theme="$themeName">
            |        <activity
            |            android:name=".MainActivity"
            |            android:exported="true">
            |            <intent-filter>
            |                <action android:name="android.intent.action.MAIN" />
            |                <category android:name="android.intent.category.LAUNCHER" />
            |            </intent-filter>
            |        </activity>
            |    </application>
            |</manifest>
        """.trimMargin()
        File(mainDir, "AndroidManifest.xml").writeText(manifestXml)

        val resValues = File(mainDir, "res/values").apply { mkdirs() }
        File(resValues, "strings.xml").writeText(
            """
            <resources>
                <string name="app_name">${appName.replace("<", "").replace(">", "")}</string>
            </resources>
            """.trimIndent()
        )

        val srcDir = File(mainDir, "java/${pkg.replace('.', '/')}").apply { mkdirs() }
        when (config.template) {
            NewProjectTemplate.KOTLIN_COMPOSE -> {
                File(srcDir, "MainActivity.kt").writeText(
                    """
                    package $pkg

                    import android.os.Bundle
                    import androidx.activity.ComponentActivity
                    import androidx.activity.compose.setContent
                    import androidx.compose.foundation.layout.Arrangement
                    import androidx.compose.foundation.layout.Column
                    import androidx.compose.foundation.layout.fillMaxSize
                    import androidx.compose.foundation.layout.padding
                    import androidx.compose.material3.Button
                    import androidx.compose.material3.MaterialTheme
                    import androidx.compose.material3.Surface
                    import androidx.compose.material3.Text
                    import androidx.compose.runtime.getValue
                    import androidx.compose.runtime.mutableIntStateOf
                    import androidx.compose.runtime.remember
                    import androidx.compose.runtime.setValue
                    import androidx.compose.ui.Alignment
                    import androidx.compose.ui.Modifier
                    import androidx.compose.ui.unit.dp

                    class MainActivity : ComponentActivity() {
                        override fun onCreate(savedInstanceState: Bundle?) {
                            super.onCreate(savedInstanceState)
                            setContent {
                                MaterialTheme {
                                    Surface(modifier = Modifier.fillMaxSize()) {
                                        var count by remember { mutableIntStateOf(0) }
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(24.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(text = "$appName", style = MaterialTheme.typography.headlineMedium)
                                            Text(text = "Count: ${'$'}count", modifier = Modifier.padding(vertical = 12.dp))
                                            Button(onClick = { count++ }) {
                                                Text("Increment")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    """.trimIndent()
                )
            }

            NewProjectTemplate.KOTLIN_VIEWS -> {
                val layoutDir = File(mainDir, "res/layout").apply { mkdirs() }
                File(layoutDir, "activity_main.xml").writeText(
                    """
                    <?xml version="1.0" encoding="utf-8"?>
                    <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                        android:layout_width="match_parent"
                        android:layout_height="match_parent"
                        android:gravity="center"
                        android:orientation="vertical"
                        android:padding="24dp">

                        <TextView
                            android:id="@+id/titleText"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="@string/app_name"
                            android:textSize="22sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/actionButton"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="16dp"
                            android:text="Tap Me" />
                    </LinearLayout>
                    """.trimIndent()
                )
                File(srcDir, "MainActivity.kt").writeText(
                    """
                    package $pkg

                    import android.os.Bundle
                    import android.widget.Button
                    import android.widget.TextView
                    import androidx.appcompat.app.AppCompatActivity

                    class MainActivity : AppCompatActivity() {
                        private var clicks = 0

                        override fun onCreate(savedInstanceState: Bundle?) {
                            super.onCreate(savedInstanceState)
                            setContentView(R.layout.activity_main)
                            val title = findViewById<TextView>(R.id.titleText)
                            val btn = findViewById<Button>(R.id.actionButton)
                            btn.setOnClickListener {
                                clicks++
                                title.text = "$appName (${'$'}clicks)"
                            }
                        }
                    }
                    """.trimIndent()
                )
            }

            NewProjectTemplate.JAVA_VIEWS -> {
                val layoutDir = File(mainDir, "res/layout").apply { mkdirs() }
                File(layoutDir, "activity_main.xml").writeText(
                    """
                    <?xml version="1.0" encoding="utf-8"?>
                    <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                        android:layout_width="match_parent"
                        android:layout_height="match_parent"
                        android:gravity="center"
                        android:orientation="vertical"
                        android:padding="24dp">

                        <TextView
                            android:id="@+id/titleText"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="@string/app_name"
                            android:textSize="22sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/actionButton"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="16dp"
                            android:text="Tap Me" />
                    </LinearLayout>
                    """.trimIndent()
                )
                File(srcDir, "MainActivity.java").writeText(
                    """
                    package $pkg;

                    import android.os.Bundle;
                    import android.widget.Button;
                    import android.widget.TextView;
                    import androidx.appcompat.app.AppCompatActivity;

                    public class MainActivity extends AppCompatActivity {
                        private int clicks = 0;

                        @Override
                        protected void onCreate(Bundle savedInstanceState) {
                            super.onCreate(savedInstanceState);
                            setContentView(R.layout.activity_main);
                            TextView title = findViewById(R.id.titleText);
                            Button btn = findViewById(R.id.actionButton);
                            btn.setOnClickListener(v -> {
                                clicks++;
                                title.setText("$appName (" + clicks + ")");
                            });
                        }
                    }
                    """.trimIndent()
                )
            }

            NewProjectTemplate.WEBVIEW_APP -> {
                val assetsWww = File(mainDir, "assets/www").apply { mkdirs() }
                File(assetsWww, "index.html").writeText(
                    """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>$appName</title>
                      <style>
                        body { font-family: system-ui, sans-serif; background: #0B111C; color: #F1F5F9; display: flex; align-items: center; justify-content: center; min-height: 100vh; margin: 0; }
                        .card { background: #131B29; border: 1px solid #1F2B3E; border-radius: 18px; padding: 28px; text-align: center; width: 84%; max-width: 340px; }
                        h1 { color: #38BDF8; font-size: 22px; margin-top: 0; }
                        button { margin-top: 14px; padding: 12px 20px; border: none; border-radius: 10px; background: #38BDF8; color: #06131E; font-weight: 700; }
                      </style>
                    </head>
                    <body>
                      <div class="card">
                        <h1>$appName</h1>
                        <p>Built with DroidForge Android WebView Scaffold.</p>
                        <button onclick="this.innerText='Running!'">Test Action</button>
                      </div>
                    </body>
                    </html>
                    """.trimIndent()
                )
                File(srcDir, "MainActivity.kt").writeText(
                    """
                    package $pkg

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
                            webView.loadUrl("file:///android_asset/www/index.html")
                            onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                                override fun handleOnBackPressed() {
                                    if (webView.canGoBack()) webView.goBack() else finish()
                                }
                            })
                        }
                    }
                    """.trimIndent()
                )
            }
        }
    }
}
