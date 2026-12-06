package com.example

import com.example.data.model.BuildVariant
import com.example.data.model.ProjectType
import com.example.data.security.SecretRedactor
import com.example.domain.ErrorLogParser
import com.example.domain.LocalBuildCompiler
import com.example.domain.ProjectImporter
import com.example.domain.WebsiteApkGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class ExampleUnitTest {

    @Test
    fun `normalizeUrl adds https when scheme missing`() {
        assertEquals("https://example.com", WebsiteApkGenerator.normalizeUrl("example.com"))
        assertEquals("http://localhost:8080", WebsiteApkGenerator.normalizeUrl("http://localhost:8080"))
    }

    @Test
    fun `sanitizePackageName produces valid android package id`() {
        assertEquals("com.droidforge.myapp", WebsiteApkGenerator.sanitizePackageName("My App!"))
        assertEquals("com.example.web_1", WebsiteApkGenerator.sanitizePackageName("com.example.web_1"))
    }

    @Test
    fun `project importer detects web html and validates structure`() {
        val tempDir = createTempDirectory("droidforge_test").toFile()
        try {
            File(tempDir, "index.html").writeText("<html><body><h1>Hello</h1></body></html>")
            File(tempDir, "app.js").writeText("console.log('ready');")

            val project = ProjectImporter.inspectProjectDirectory(tempDir, "WebDemo")
            assertEquals(ProjectType.WEB_HTML, project.type)
            assertEquals("index.html", project.entryHtmlRelativePath)
            assertTrue(project.detectedLanguages.contains("HTML"))
            assertTrue(project.detectedLanguages.contains("JavaScript"))
            assertTrue(ProjectImporter.scanProjectForBuildIssues(project).isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `project importer supports file folder crud and blocks path traversal`() {
        val tempDir = createTempDirectory("droidforge_crud_test").toFile()
        try {
            assertTrue(ProjectImporter.createFolder(tempDir.absolutePath, "app/src/main").isSuccess)
            assertTrue(ProjectImporter.createFile(tempDir.absolutePath, "app/src/main/Test.kt", "class Test {}").isSuccess)
            assertTrue(File(tempDir, "app/src/main/Test.kt").exists())

            val renamed = ProjectImporter.renameEntry(tempDir.absolutePath, "app/src/main/Test.kt", "Renamed.kt")
            assertTrue(renamed.isSuccess)
            assertEquals("app/src/main/Renamed.kt", renamed.getOrNull())
            assertTrue(File(tempDir, "app/src/main/Renamed.kt").exists())

            assertTrue(ProjectImporter.createFile(tempDir.absolutePath, "../outside.txt", "bad").isFailure)
            assertTrue(ProjectImporter.deleteEntry(tempDir.absolutePath, "app/src/main/Renamed.kt").isSuccess)
            assertFalse(File(tempDir, "app/src/main/Renamed.kt").exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `workflow yaml template supports debug and release variants`() {
        val debugYml = WebsiteApkGenerator.buildWorkflowYaml(ProjectType.ANDROID_GRADLE, BuildVariant.DEBUG)
        assertTrue(debugYml.contains("assembleDebug"))
        assertTrue(debugYml.contains("gradle-version"))
        assertTrue(debugYml.contains("Configure Android SDK"))
        assertTrue(debugYml.contains("local.properties"))

        val releaseYml = WebsiteApkGenerator.buildWorkflowYaml(ProjectType.ANDROID_GRADLE, BuildVariant.RELEASE)
        assertTrue(releaseYml.contains("assembleRelease"))

        val flutterYml = WebsiteApkGenerator.buildWorkflowYaml(ProjectType.FLUTTER, BuildVariant.RELEASE)
        assertTrue(flutterYml.contains("flutter build apk --release"))
        assertTrue(flutterYml.contains("Configure Android SDK"))
    }

    @Test
    fun `local compiler catches unbalanced kotlin braces, invalid xml line, and missing manifest`() {
        val tempDir = createTempDirectory("droidforge_compile_test").toFile()
        try {
            File(tempDir, "app/src/main/res/layout").mkdirs()
            File(tempDir, "settings.gradle.kts").writeText("rootProject.name = \"Test\"")
            File(tempDir, "app/build.gradle.kts").writeText("android { compileSdk = 35 namespace = \"com.t.a\" }")
            File(tempDir, "app/MainActivity.kt").writeText("package com.t.a\nclass MainActivity {\n  fun broken() {\n")
            File(tempDir, "app/src/main/res/layout/activity_main.xml").writeText("<LinearLayout>\n  <TextView>\n</LinearLayout>")

            val project = ProjectImporter.inspectProjectDirectory(tempDir, "BrokenApp")
            val report = LocalBuildCompiler.runPreCompileCheck(project)
            assertFalse(report.passed)
            assertTrue(report.errors.any { it.contains("AndroidManifest.xml") })
            assertTrue(report.errors.any { it.contains("Unbalanced curly braces") })
            assertTrue(report.structuredErrors.any { it.filePath.endsWith("MainActivity.kt") && it.lineNumber != null })
            assertTrue(report.structuredErrors.any { it.filePath.endsWith("activity_main.xml") && it.lineNumber != null })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `error log parser extracts kotlinc javac xml and gradle errors with line numbers`() {
        val sampleLog = """
            e: file:///workspace/app/src/main/java/com/demo/Main.kt:42:13 Unresolved reference: foo
            /workspace/app/src/main/java/com/demo/Helper.java:19: error: ';' expected
            app/src/main/res/values/strings.xml:5: AAPT: error: not well-formed (invalid token)
            Build file '/workspace/app/build.gradle.kts' line: 28
            Could not find method implementationx()
        """.trimIndent()

        val parsed = ErrorLogParser.parseErrors(sampleLog, "/workspace")
        assertEquals(4, parsed.size)

        val kt = parsed[0]
        assertEquals("app/src/main/java/com/demo/Main.kt", kt.filePath)
        assertEquals(42, kt.lineNumber)
        assertEquals("Unresolved reference: foo", kt.message)

        val java = parsed[1]
        assertEquals("app/src/main/java/com/demo/Helper.java", java.filePath)
        assertEquals(19, java.lineNumber)

        val xml = parsed[2]
        assertEquals("app/src/main/res/values/strings.xml", xml.filePath)
        assertEquals(5, xml.lineNumber)

        val gradle = parsed[3]
        assertEquals("app/build.gradle.kts", gradle.filePath)
        assertEquals(28, gradle.lineNumber)
        assertNotNull(gradle.message)
    }

    @Test
    fun `secret redactor scrubs tokens, api keys, and keystore passwords`() {
        val raw = """
            Authorization: Bearer ghp_1234567890abcdef12345
            gemini=AIzaSyA1234567890abcdefXYZ
            groq=gsk_supersecretgroqkey123456
            storePassword=mySuperSecretStorePass
            custom=myCustomSecretValue
        """.trimIndent()

        val redacted = SecretRedactor.redact(raw, listOf("myCustomSecretValue"))
        assertFalse(redacted.contains("ghp_1234567890"))
        assertFalse(redacted.contains("AIzaSyA123456"))
        assertFalse(redacted.contains("gsk_supersecret"))
        assertFalse(redacted.contains("mySuperSecretStorePass"))
        assertFalse(redacted.contains("myCustomSecretValue"))
        assertTrue(redacted.contains("[REDACTED]"))
    }

    @Test
    fun `ai engine model filters reject tts, audio, guard, and classification models`() {
        assertTrue(com.example.data.remote.AiEngineRepository.isTextChatGeminiModel("gemini-2.5-flash"))
        assertTrue(com.example.data.remote.AiEngineRepository.isTextChatGeminiModel("gemini-2.0-flash"))
        assertFalse(com.example.data.remote.AiEngineRepository.isTextChatGeminiModel("gemini-2.5-flash-preview-tts"))
        assertFalse(com.example.data.remote.AiEngineRepository.isTextChatGeminiModel("gemini-2.5-flash-native-audio-dialog"))
        assertFalse(com.example.data.remote.AiEngineRepository.isTextChatGeminiModel("imagen-3.0-generate-002"))

        assertTrue(com.example.data.remote.AiEngineRepository.isTextChatGroqModel("llama-3.3-70b-versatile"))
        assertTrue(com.example.data.remote.AiEngineRepository.isTextChatGroqModel("llama-3.1-8b-instant"))
        assertFalse(com.example.data.remote.AiEngineRepository.isTextChatGroqModel("meta-llama/llama-prompt-guard-2-86m"))
        assertFalse(com.example.data.remote.AiEngineRepository.isTextChatGroqModel("whisper-large-v3"))
        assertFalse(com.example.data.remote.AiEngineRepository.isTextChatGroqModel("playai-tts"))
    }
}
