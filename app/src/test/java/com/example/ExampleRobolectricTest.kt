package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BuildVariant
import com.example.data.model.GradleConfig
import com.example.data.model.NewProjectConfig
import com.example.data.model.NewProjectTemplate
import com.example.data.model.ProjectType
import com.example.data.model.SdkConfig
import com.example.data.model.SigningConfig
import com.example.data.model.WebsiteApkConfig
import com.example.domain.AndroidProjectGenerator
import com.example.domain.DeviceResourceMonitor
import com.example.domain.LocalBuildCompiler
import com.example.domain.ProjectImporter
import com.example.domain.ToolchainManager
import com.example.domain.WebsiteApkGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `app name is DroidForge`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DroidForge", appName)
    }

    @Test
    fun `website apk generator creates valid gradle android project`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = WebsiteApkGenerator.generateWebsiteApkProject(
            context,
            WebsiteApkConfig(
                url = "example.com",
                appName = "SamplePortal",
                packageName = "com.test.portal"
            )
        )
        assertTrue(result.isSuccess)
        val project = result.getOrThrow()
        assertEquals(ProjectType.ANDROID_GRADLE, project.type)
        val root = File(project.rootDirPath)
        assertTrue(File(root, "app/src/main/AndroidManifest.xml").exists())
        assertTrue(File(root, ".github/workflows/droidforge-build.yml").exists())
        assertTrue(ProjectImporter.scanProjectForBuildIssues(project).isEmpty())
    }

    @Test
    fun `android project generator creates valid projects for all templates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (template in NewProjectTemplate.entries) {
            val res = AndroidProjectGenerator.createProject(
                context,
                NewProjectConfig(
                    appName = "Demo${template.name}",
                    packageName = "com.test.${template.name.lowercase()}",
                    template = template
                )
            )
            assertTrue("Template ${template.name} should succeed", res.isSuccess)
            val proj = res.getOrThrow()
            val report = LocalBuildCompiler.runPreCompileCheck(proj)
            assertTrue("Template ${template.name} should pass pre-compile: ${report.errors}", report.passed)
        }
    }

    @Test
    fun `device resource monitor captures positive hardware metrics`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hw = DeviceResourceMonitor.capture(context)
        assertTrue(hw.cpuCores >= 1)
        assertTrue(hw.recommendedHeapMb >= 512)
        assertTrue(hw.recommendedWorkers >= 1)
    }

    @Test
    fun `local build fails honestly without fake apk when sdk tools are missing`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val project = AndroidProjectGenerator.createProject(
            context,
            NewProjectConfig(
                appName = "HonestBuild",
                packageName = "com.test.honestbuild",
                template = NewProjectTemplate.KOTLIN_VIEWS
            )
        ).getOrThrow()

        val fakeSdk = SdkConfig(
            sdkPath = "/nonexistent/android_sdk_path",
            jdkPath = "/nonexistent/jdk_path",
            gradleHome = "/nonexistent/gradle_home"
        )
        val audit = ToolchainManager.auditToolchain(context, fakeSdk)
        assertFalse(audit.isReadyForLocalApkBuild)
        assertTrue(audit.missingRequired.isNotEmpty())

        val buildReport = LocalBuildCompiler.executeLocalBuild(
            context = context,
            project = project,
            sdkConfig = fakeSdk,
            gradleConfig = GradleConfig(),
            signingConfig = SigningConfig(),
            signingPasswords = null,
            variant = BuildVariant.DEBUG
        )
        assertFalse(buildReport.passed)
        assertNull(buildReport.apkProducedPath)
        assertTrue(buildReport.errors.isNotEmpty())
    }
}
