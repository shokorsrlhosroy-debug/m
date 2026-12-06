package com.example.domain

import android.content.Context
import com.example.data.model.SdkConfig
import com.example.data.model.ToolchainAuditReport
import com.example.data.model.ToolchainComponentStatus
import java.io.File

object ToolchainManager {

    fun auditToolchain(context: Context, sdkConfig: SdkConfig): ToolchainAuditReport {
        val explicitSdk = sdkConfig.sdkPath.isNotBlank()
        val explicitJdk = sdkConfig.jdkPath.isNotBlank()
        val explicitGradle = sdkConfig.gradleHome.isNotBlank()

        val sdkCandidates = if (explicitSdk) {
            listOf(sdkConfig.sdkPath.trim())
        } else {
            listOfNotNull(
                System.getenv("ANDROID_SDK_ROOT")?.takeIf { it.isNotBlank() },
                System.getenv("ANDROID_HOME")?.takeIf { it.isNotBlank() },
                File(context.filesDir, "android-sdk").absolutePath,
                "/data/data/com.termux/files/home/android-sdk"
            ).distinct()
        }

        val jdkCandidates = if (explicitJdk) {
            listOf(sdkConfig.jdkPath.trim())
        } else {
            listOfNotNull(
                System.getenv("JAVA_HOME")?.takeIf { it.isNotBlank() },
                "/data/data/com.termux/files/usr/lib/jvm/java-17-openjdk",
                "/data/data/com.termux/files/usr"
            ).distinct()
        }

        val gradleCandidates = if (explicitGradle) {
            listOf(sdkConfig.gradleHome.trim())
        } else {
            listOfNotNull(
                System.getenv("GRADLE_HOME")?.takeIf { it.isNotBlank() },
                "/data/data/com.termux/files/usr/share/gradle",
                "/data/data/com.termux/files/usr"
            ).distinct()
        }

        val resolvedSdkDir = sdkCandidates.map(::File).firstOrNull { it.exists() && it.isDirectory }
        val resolvedJdkDir = jdkCandidates.map(::File).firstOrNull { dir ->
            File(dir, "bin/javac").let { it.exists() && it.canExecute() }
        }

        val javacFile = resolvedJdkDir?.let { File(it, "bin/javac") }
            ?: if (!explicitJdk) findExecutableInPath("javac") else null
        val kotlincFile = if (!explicitJdk) {
            findExecutableInPath("kotlinc")
                ?: File("/data/data/com.termux/files/usr/bin/kotlinc").takeIf { it.exists() && it.canExecute() }
        } else {
            File(sdkConfig.jdkPath.trim(), "bin/kotlinc").takeIf { it.exists() && it.canExecute() }
        }

        val platformJar = resolvedSdkDir?.let { sdk ->
            val targetJar = File(sdk, "platforms/android-${sdkConfig.compileSdk}/android.jar")
            if (targetJar.exists()) targetJar else {
                File(sdk, "platforms").listFiles()
                    ?.firstOrNull { File(it, "android.jar").exists() }
                    ?.let { File(it, "android.jar") }
            }
        }

        val buildToolsDir = resolvedSdkDir?.let { sdk ->
            val preferred = File(sdk, "build-tools/${sdkConfig.buildToolsVersion}")
            if (preferred.exists() && preferred.isDirectory) preferred else {
                File(sdk, "build-tools").listFiles()
                    ?.filter { it.isDirectory }
                    ?.sortedByDescending { it.name }
                    ?.firstOrNull()
            }
        }

        val aapt2File = buildToolsDir?.let { File(it, "aapt2") }?.takeIf { it.exists() && it.canExecute() }
            ?: if (!explicitSdk) findExecutableInPath("aapt2") else null
        val d8File = buildToolsDir?.let { File(it, "d8") }?.takeIf { it.exists() && it.canExecute() }
            ?: if (!explicitSdk) findExecutableInPath("d8") else null
        val zipalignFile = buildToolsDir?.let { File(it, "zipalign") }?.takeIf { it.exists() && it.canExecute() }
            ?: if (!explicitSdk) findExecutableInPath("zipalign") else null
        val apksignerFile = buildToolsDir?.let { File(it, "apksigner") }?.takeIf { it.exists() && it.canExecute() }
            ?: if (!explicitSdk) findExecutableInPath("apksigner") else null

        val gradleBin = gradleCandidates.map(::File)
            .map { File(it, "bin/gradle") }
            .firstOrNull { it.exists() && it.canExecute() }
            ?: if (!explicitGradle) findExecutableInPath("gradle") else null

        val components = listOf(
            ToolchainComponentStatus(
                name = "JDK Compiler (javac)",
                executableOrPath = javacFile?.absolutePath ?: "Not configured",
                isAvailable = javacFile != null,
                versionOrNote = if (javacFile != null) "Ready (${javacFile.parentFile?.parentFile?.name ?: "JDK"})" else "Missing JDK 17+ javac binary",
                isRequired = true
            ),
            ToolchainComponentStatus(
                name = "Android SDK Platform",
                executableOrPath = platformJar?.absolutePath ?: "platforms/android-${sdkConfig.compileSdk}/android.jar",
                isAvailable = platformJar != null,
                versionOrNote = if (platformJar != null) "Found ${platformJar.parentFile?.name}" else "Missing android.jar for API ${sdkConfig.compileSdk}",
                isRequired = true
            ),
            ToolchainComponentStatus(
                name = "AAPT2 Resource Compiler",
                executableOrPath = aapt2File?.absolutePath ?: "build-tools/${sdkConfig.buildToolsVersion}/aapt2",
                isAvailable = aapt2File != null,
                versionOrNote = if (aapt2File != null) "Executable (${buildToolsDir?.name ?: "PATH"})" else "Missing aapt2 binary",
                isRequired = true
            ),
            ToolchainComponentStatus(
                name = "D8 DEX Compiler",
                executableOrPath = d8File?.absolutePath ?: "build-tools/${sdkConfig.buildToolsVersion}/d8",
                isAvailable = d8File != null,
                versionOrNote = if (d8File != null) "Executable" else "Missing d8 binary",
                isRequired = true
            ),
            ToolchainComponentStatus(
                name = "APKSigner & Zipalign",
                executableOrPath = apksignerFile?.absolutePath ?: "build-tools/${sdkConfig.buildToolsVersion}/apksigner",
                isAvailable = apksignerFile != null && zipalignFile != null,
                versionOrNote = when {
                    apksignerFile != null && zipalignFile != null -> "Ready for Debug & Release signing"
                    apksignerFile != null -> "Missing zipalign"
                    else -> "Missing apksigner & zipalign"
                },
                isRequired = true
            ),
            ToolchainComponentStatus(
                name = "APK Signer (Built-in)",
                executableOrPath = "com.android.tools.build:apksig",
                isAvailable = true,
                versionOrNote = "Embedded in DroidForge (v1/v2/v3 verified)",
                isRequired = false
            ),
            ToolchainComponentStatus(
                name = "Gradle CLI",
                executableOrPath = gradleBin?.absolutePath ?: "gradle",
                isAvailable = gradleBin != null,
                versionOrNote = if (gradleBin != null) "Available (${gradleBin.absolutePath})" else "Missing local Gradle CLI (wrapper needs JDK + network)",
                isRequired = false
            ),
            ToolchainComponentStatus(
                name = "Kotlin Compiler (kotlinc)",
                executableOrPath = kotlincFile?.absolutePath ?: "kotlinc",
                isAvailable = kotlincFile != null,
                versionOrNote = if (kotlincFile != null) "Available" else "Not found in PATH (required for standalone Kotlin compilation)",
                isRequired = false
            )
        )

        val missingRequired = components.filter { it.isRequired && !it.isAvailable }.map { it.name }
        val ready = missingRequired.isEmpty()

        val summary = if (ready) {
            "Local Android SDK & Build Tools detected and executable."
        } else {
            "Local APK compilation requires ${missingRequired.size} missing SDK/Build Tool component(s): ${missingRequired.joinToString(", ")}. Configure valid SDK/JDK paths in Settings or use independent GitHub Actions Cloud Build."
        }

        return ToolchainAuditReport(
            components = components,
            isReadyForLocalApkBuild = ready,
            missingRequired = missingRequired,
            summaryMessage = summary
        )
    }

    private fun findExecutableInPath(binary: String): File? {
        val pathEnv = System.getenv("PATH") ?: return null
        return pathEnv.split(File.pathSeparatorChar)
            .asSequence()
            .filter { it.isNotBlank() }
            .map { File(it, binary) }
            .firstOrNull { it.exists() && it.isFile && it.canExecute() }
    }
}
