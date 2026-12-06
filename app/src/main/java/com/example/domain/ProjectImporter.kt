package com.example.domain

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.ImportedProject
import com.example.data.model.ProjectFileNode
import com.example.data.model.ProjectType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

object ProjectImporter {

    private fun projectsBaseDir(context: Context): File =
        File(context.filesDir, "projects").apply { mkdirs() }

    fun getDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "imported_project"
    }

    suspend fun importZipFromUri(context: Context, uri: Uri): Result<ImportedProject> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = getDisplayName(context, uri)
            val baseName = fileName.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "project" }
            val targetDir = File(projectsBaseDir(context), "${baseName}_${System.currentTimeMillis()}").apply { mkdirs() }
            val canonicalRoot = targetDir.canonicalPath

            context.contentResolver.openInputStream(uri)?.use { raw ->
                ZipInputStream(BufferedInputStream(raw)).use { zis ->
                    var entry = zis.nextEntry
                    var extractedCount = 0
                    while (entry != null) {
                        val outFile = File(targetDir, entry.name)
                        val canonicalOut = outFile.canonicalPath
                        if (!canonicalOut.startsWith(canonicalRoot + File.separator) && canonicalOut != canonicalRoot) {
                            throw SecurityException("Blocked unsafe ZIP path traversal: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                zis.copyTo(fos)
                            }
                            extractedCount++
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                    if (extractedCount == 0) {
                        targetDir.deleteRecursively()
                        error("The selected file is empty or not a valid ZIP archive.")
                    }
                }
            } ?: error("Unable to open selected ZIP file.")

            // Unwrap single top-level wrapper folder if present
            val topChildren = targetDir.listFiles()?.toList().orEmpty()
            val effectiveRoot = if (topChildren.size == 1 && topChildren[0].isDirectory) {
                topChildren[0]
            } else {
                targetDir
            }

            inspectProjectDirectory(effectiveRoot, baseName)
        }
    }

    suspend fun importHtmlFromUri(context: Context, uri: Uri): Result<ImportedProject> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = getDisplayName(context, uri)
            val safeName = fileName.ifBlank { "index.html" }
            val baseSlug = safeName.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "html_app" }
            val targetDir = File(projectsBaseDir(context), "${baseSlug}_${System.currentTimeMillis()}").apply { mkdirs() }
            val destFile = File(targetDir, if (safeName.endsWith(".html", true) || safeName.endsWith(".htm", true)) safeName else "$safeName.html")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected HTML file.")

            inspectProjectDirectory(targetDir, baseSlug)
        }
    }

    fun inspectProjectDirectory(rootDir: File, displayName: String? = null): ImportedProject {
        val nodes = mutableListOf<ProjectFileNode>()
        val langs = linkedSetOf<String>()
        var totalSize = 0L
        var hasGradle = false
        var hasManifest = false
        var hasPubspec = false
        var entryHtml: String? = null

        rootDir.walkTopDown()
            .filter { it != rootDir }
            .forEach { file ->
                val rel = file.relativeTo(rootDir).path.replace('\\', '/')
                if (rel.startsWith(".git/") || rel.startsWith("build/") || rel.contains("/build/")) return@forEach
                val lang = detectLanguage(file.name, file.isDirectory)
                if (!file.isDirectory) {
                    totalSize += file.length()
                    if (lang != "Other" && lang != "Config") langs.add(lang)
                }
                if (file.name.equals("build.gradle", true) || file.name.equals("build.gradle.kts", true)) hasGradle = true
                if (file.name.equals("AndroidManifest.xml", true)) hasManifest = true
                if (file.name.equals("pubspec.yaml", true)) hasPubspec = true
                if (!file.isDirectory && (file.name.endsWith(".html", true) || file.name.endsWith(".htm", true))) {
                    if (entryHtml == null || file.name.equals("index.html", true)) {
                        entryHtml = rel
                    }
                }
                nodes.add(
                    ProjectFileNode(
                        relativePath = rel,
                        name = file.name,
                        isDirectory = file.isDirectory,
                        sizeBytes = if (file.isDirectory) 0L else file.length(),
                        language = lang
                    )
                )
            }

        val type = when {
            hasPubspec -> ProjectType.FLUTTER
            hasGradle || hasManifest -> ProjectType.ANDROID_GRADLE
            entryHtml != null -> ProjectType.WEB_HTML
            else -> ProjectType.GENERIC_CODE
        }

        val sortedNodes = nodes.sortedWith(compareBy<ProjectFileNode> { !it.isDirectory }.thenBy { it.relativePath.lowercase() })

        return ImportedProject(
            id = rootDir.absolutePath.hashCode().toString(),
            name = displayName ?: rootDir.name,
            rootDirPath = rootDir.absolutePath,
            type = type,
            detectedLanguages = langs.toList(),
            files = sortedNodes,
            entryHtmlRelativePath = entryHtml,
            totalSizeBytes = totalSize
        )
    }

    fun listSavedProjects(context: Context): List<ImportedProject> {
        val base = projectsBaseDir(context)
        return base.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { folder ->
                runCatching {
                    val children = folder.listFiles()?.toList().orEmpty()
                    val effective = if (children.size == 1 && children[0].isDirectory) children[0] else folder
                    inspectProjectDirectory(effective, folder.name.substringBeforeLast('_').ifBlank { folder.name })
                }.getOrNull()
            }
            .orEmpty()
    }

    fun clearAllSavedProjects(context: Context) {
        projectsBaseDir(context).deleteRecursively()
        projectsBaseDir(context).mkdirs()
    }

    fun readFileText(rootDirPath: String, relativePath: String): String {
        val file = File(rootDirPath, relativePath)
        return if (file.exists() && file.isFile && file.length() <= 1_000_000L) {
            file.readText(Charsets.UTF_8)
        } else {
            ""
        }
    }

    fun writeFileText(rootDirPath: String, relativePath: String, content: String): Result<Unit> = runCatching {
        val root = File(rootDirPath).canonicalFile
        val target = File(root, relativePath).canonicalFile
        require(target.path.startsWith(root.path + File.separator)) { "Invalid target path" }
        target.parentFile?.mkdirs()
        target.writeText(content, Charsets.UTF_8)
    }

    fun createFile(rootDirPath: String, relativePath: String, initialContent: String = ""): Result<Unit> = runCatching {
        val cleanRel = relativePath.trim().trimStart('/')
        require(cleanRel.isNotBlank()) { "File path cannot be empty." }
        val root = File(rootDirPath).canonicalFile
        val target = File(root, cleanRel).canonicalFile
        require(target.path.startsWith(root.path + File.separator)) { "Invalid file path." }
        require(!target.exists()) { "A file or folder already exists at $cleanRel" }
        target.parentFile?.mkdirs()
        target.writeText(initialContent, Charsets.UTF_8)
    }

    fun createFolder(rootDirPath: String, relativePath: String): Result<Unit> = runCatching {
        val cleanRel = relativePath.trim().trimStart('/')
        require(cleanRel.isNotBlank()) { "Folder path cannot be empty." }
        val root = File(rootDirPath).canonicalFile
        val target = File(root, cleanRel).canonicalFile
        require(target.path.startsWith(root.path + File.separator)) { "Invalid folder path." }
        if (!target.exists()) {
            require(target.mkdirs()) { "Unable to create folder $cleanRel" }
        }
    }

    fun renameEntry(rootDirPath: String, oldRelativePath: String, newName: String): Result<String> = runCatching {
        val cleanNew = newName.trim()
        require(cleanNew.isNotBlank() && !cleanNew.contains('/') && !cleanNew.contains('\\')) {
            "Enter a valid file or folder name."
        }
        val root = File(rootDirPath).canonicalFile
        val source = File(root, oldRelativePath).canonicalFile
        require(source.path.startsWith(root.path + File.separator) && source.exists()) { "Source does not exist." }
        val dest = File(source.parentFile, cleanNew).canonicalFile
        require(dest.path.startsWith(root.path + File.separator)) { "Invalid destination path." }
        require(!dest.exists()) { "'$cleanNew' already exists." }
        require(source.renameTo(dest)) { "Rename failed." }
        dest.relativeTo(root).path.replace('\\', '/')
    }

    fun deleteEntry(rootDirPath: String, relativePath: String): Result<Unit> = runCatching {
        val root = File(rootDirPath).canonicalFile
        val target = File(root, relativePath).canonicalFile
        require(target.path.startsWith(root.path + File.separator) && target.exists()) { "Target not found." }
        require(target.deleteRecursively()) { "Unable to delete $relativePath" }
    }

    fun deleteProject(context: Context, project: ImportedProject): Result<Unit> = runCatching {
        val base = projectsBaseDir(context).canonicalFile
        val dir = File(project.rootDirPath).canonicalFile
        require(dir.path.startsWith(base.path + File.separator)) { "Cannot delete outside projects directory." }
        val topFolder = generateSequence(dir) { it.parentFile }.firstOrNull { it.parentFile == base } ?: dir
        require(topFolder.deleteRecursively()) { "Failed to remove project files." }
    }

    data class ProjectBuildMeta(
        val packageName: String,
        val versionName: String,
        val versionCode: Long
    )

    fun extractProjectBuildMetadata(project: ImportedProject): ProjectBuildMeta {
        val root = File(project.rootDirPath)
        val gradleFile = listOf("app/build.gradle.kts", "app/build.gradle")
            .map { File(root, it) }
            .firstOrNull { it.exists() }
        val text = gradleFile?.readText().orEmpty()
        val pkg = Regex("""applicationId\s*=?\s*["']([^"']+)["']""").find(text)?.groupValues?.getOrNull(1)
            ?: Regex("""namespace\s*=?\s*["']([^"']+)["']""").find(text)?.groupValues?.getOrNull(1)
            ?: "com.droidforge.${project.name.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "app" }}"
        val vName = Regex("""versionName\s*=?\s*["']([^"']+)["']""").find(text)?.groupValues?.getOrNull(1) ?: "1.0"
        val vCode = Regex("""versionCode\s*=?\s*(\d+)""").find(text)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 1L
        return ProjectBuildMeta(pkg, vName, vCode)
    }

    suspend fun exportDirectoryToZip(sourceDir: File, outputStream: OutputStream): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var count = 0
            ZipOutputStream(outputStream).use { zos ->
                sourceDir.walkTopDown().filter { it.isFile }.forEach { file ->
                    val rel = file.relativeTo(sourceDir).path.replace('\\', '/')
                    zos.putNextEntry(ZipEntry(rel))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                    count++
                }
            }
            count
        }
    }

    fun scanProjectForBuildIssues(project: ImportedProject): List<String> {
        val issues = mutableListOf<String>()
        val root = File(project.rootDirPath)
        if (!root.exists()) return listOf("Project directory not found on disk.")

        when (project.type) {
            ProjectType.ANDROID_GRADLE -> {
                val manifest = project.files.firstOrNull { it.name.equals("AndroidManifest.xml", true) }
                if (manifest == null) {
                    issues.add("Missing AndroidManifest.xml in project tree.")
                } else {
                    val xmlFile = File(root, manifest.relativePath)
                    runCatching {
                        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile)
                    }.onFailure { err ->
                        issues.add("Malformed XML in ${manifest.relativePath}: ${err.message}")
                    }
                }
                val appGradle = project.files.firstOrNull {
                    it.relativePath.endsWith("app/build.gradle.kts", true) ||
                        it.relativePath.endsWith("app/build.gradle", true)
                }
                if (appGradle != null) {
                    val content = File(root, appGradle.relativePath).readText()
                    if (!content.contains("compileSdk")) {
                        issues.add("${appGradle.relativePath}: Missing compileSdk configuration.")
                    }
                    if (!content.contains("applicationId") && !content.contains("namespace")) {
                        issues.add("${appGradle.relativePath}: Missing namespace or applicationId.")
                    }
                }
            }
            ProjectType.WEB_HTML -> {
                val entry = project.entryHtmlRelativePath
                if (entry == null) {
                    issues.add("No entry .html file found in project.")
                } else {
                    val html = File(root, entry).readText()
                    if (!html.contains("<html", ignoreCase = true) && !html.contains("<body", ignoreCase = true)) {
                        issues.add("$entry: Missing <html> or <body> structure.")
                    }
                }
            }
            ProjectType.FLUTTER -> {
                val pubspec = File(root, "pubspec.yaml")
                if (!pubspec.exists()) {
                    issues.add("Missing pubspec.yaml for Flutter project.")
                } else if (!pubspec.readText().contains("name:")) {
                    issues.add("pubspec.yaml: Missing required 'name:' field.")
                }
            }
            else -> Unit
        }
        return issues
    }

    private fun detectLanguage(fileName: String, isDir: Boolean): String {
        if (isDir) return "Folder"
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "kt", "kts" -> "Kotlin"
            "java" -> "Java"
            "html", "htm" -> "HTML"
            "css" -> "CSS"
            "js", "mjs" -> "JavaScript"
            "ts", "tsx" -> "TypeScript"
            "jsx" -> "JSX"
            "dart" -> "Dart"
            "py" -> "Python"
            "xml" -> "XML"
            "json" -> "JSON"
            "yaml", "yml" -> "YAML"
            "gradle", "properties" -> "Gradle"
            else -> "Other"
        }
    }
}
