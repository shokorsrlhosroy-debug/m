package com.example.domain

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import com.example.data.model.ApkAnalysisResult
import com.example.data.model.ApkEntryInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.android.apksig.ApkVerifier
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

object ApkAnalyzer {

    suspend fun analyzeApkFromUri(context: Context, uri: Uri): Result<ApkAnalysisResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = ProjectImporter.getDisplayName(context, uri)
            val cacheDir = File(context.cacheDir, "apk_inspect").apply { mkdirs() }
            val localApk = File(cacheDir, "inspect_${System.currentTimeMillis()}.apk")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(localApk).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Could not read APK stream.")

            analyzeLocalApk(context, localApk, fileName)
        }
    }

    @Suppress("DEPRECATION")
    fun analyzeLocalApk(context: Context, apkFile: File, displayFileName: String): ApkAnalysisResult {
        val pm = context.packageManager
        val flags = PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PERMISSIONS or
            PackageManager.GET_META_DATA

        val pkgInfo: PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        }

        var appName = displayFileName.removeSuffix(".apk")
        var iconBitmap: Bitmap? = null
        var minSdk: Int? = null
        var targetSdk: Int? = null

        val appInfo = pkgInfo?.applicationInfo
        if (appInfo != null) {
            appInfo.sourceDir = apkFile.absolutePath
            appInfo.publicSourceDir = apkFile.absolutePath
            runCatching {
                appName = pm.getApplicationLabel(appInfo).toString().ifBlank { appName }
            }
            runCatching {
                val drawable = pm.getApplicationIcon(appInfo)
                iconBitmap = drawableToBitmap(drawable)
            }
            minSdk = appInfo.minSdkVersion
            targetSdk = appInfo.targetSdkVersion
        }

        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode else pkgInfo.versionCode.toLong()
        } else {
            0L
        }

        val permissions = pkgInfo?.requestedPermissions?.toList().orEmpty()
        val activities = pkgInfo?.activities?.map { it.name }.orEmpty()
        val services = pkgInfo?.services?.map { it.name }.orEmpty()
        val receivers = pkgInfo?.receivers?.map { it.name }.orEmpty()

        var dexCount = 0
        val abis = linkedSetOf<String>()
        val signatures = mutableListOf<String>()
        val webAssets = mutableListOf<String>()
        val entries = mutableListOf<ApkEntryInfo>()

        ZipFile(apkFile).use { zip ->
            val enum = zip.entries()
            while (enum.hasMoreElements()) {
                val e = enum.nextElement()
                val path = e.name
                entries.add(
                    ApkEntryInfo(
                        path = path,
                        compressedSize = e.compressedSize.coerceAtLeast(0L),
                        uncompressedSize = e.size.coerceAtLeast(0L)
                    )
                )
                if (path.matches(Regex("^classes\\d*\\.dex$"))) {
                    dexCount++
                }
                if (path.startsWith("lib/") && path.count { it == '/' } >= 2) {
                    abis.add(path.removePrefix("lib/").substringBefore('/'))
                }
                if (path.startsWith("META-INF/") &&
                    (path.endsWith(".RSA", true) ||
                        path.endsWith(".DSA", true) ||
                        path.endsWith(".EC", true) ||
                        path.endsWith(".SF", true))
                ) {
                    signatures.add(path.substringAfterLast('/'))
                }
                if (path.startsWith("assets/") &&
                    (path.endsWith(".html", true) || path.endsWith(".htm", true) || path.endsWith(".js", true))
                ) {
                    webAssets.add(path)
                }
            }
        }

        runCatching {
            val vResult = ApkVerifier.Builder(apkFile).build().verify()
            val schemes = buildList {
                if (vResult.isVerifiedUsingV1Scheme) add("v1")
                if (vResult.isVerifiedUsingV2Scheme) add("v2")
                if (vResult.isVerifiedUsingV3Scheme) add("v3")
                if (vResult.isVerifiedUsingV31Scheme) add("v3.1")
            }
            if (vResult.isVerified && schemes.isNotEmpty()) {
                signatures.add(0, "Verified (${schemes.joinToString("+")})")
            } else if (!vResult.isVerified) {
                signatures.add(0, "Unverified / Unsigned")
            }
        }

        return ApkAnalysisResult(
            fileName = displayFileName,
            localApkPath = apkFile.absolutePath,
            fileSizeBytes = apkFile.length(),
            appName = appName,
            packageName = pkgInfo?.packageName ?: "Unknown (invalid or encrypted manifest)",
            versionName = pkgInfo?.versionName ?: "Unknown",
            versionCode = versionCode,
            minSdk = minSdk,
            targetSdk = targetSdk,
            permissions = permissions,
            activities = activities,
            services = services,
            receivers = receivers,
            dexCount = dexCount,
            nativeAbis = abis.toList().sorted(),
            signatureEntries = signatures.sorted(),
            totalEntries = entries.size,
            webAssetPaths = webAssets.sorted(),
            allEntries = entries.sortedBy { it.path },
            iconBitmap = iconBitmap
        )
    }

    suspend fun extractApkEntryToUri(
        context: Context,
        localApkPath: String,
        entryPath: String,
        destUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            ZipFile(File(localApkPath)).use { zip ->
                val entry = zip.getEntry(entryPath) ?: error("Entry not found: $entryPath")
                zip.getInputStream(entry).use { input ->
                    context.contentResolver.openOutputStream(destUri)?.use { output ->
                        input.copyTo(output)
                    } ?: error("Unable to write to destination file.")
                }
            }
            Unit
        }
    }

    suspend fun saveIconPngToUri(context: Context, bitmap: Bitmap, destUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Unable to open output stream for icon.")
                Unit
            }
        }

    suspend fun extractWebAssetsToHtmlProject(
        context: Context,
        analysis: ApkAnalysisResult
    ): Result<com.example.data.model.ImportedProject> = withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.filesDir, "projects/apk_web_${System.currentTimeMillis()}").apply { mkdirs() }
            var extracted = 0
            ZipFile(File(analysis.localApkPath)).use { zip ->
                for (entryPath in analysis.allEntries.map { it.path }.filter { it.startsWith("assets/") && !it.endsWith("/") }) {
                    val rel = entryPath.removePrefix("assets/")
                    val target = File(outDir, rel)
                    if (!target.canonicalPath.startsWith(outDir.canonicalPath)) continue
                    target.parentFile?.mkdirs()
                    zip.getInputStream(zip.getEntry(entryPath)).use { input ->
                        FileOutputStream(target).use { output -> input.copyTo(output) }
                    }
                    extracted++
                }
            }
            if (extracted == 0) error("No web assets found inside this APK.")
            ProjectImporter.inspectProjectDirectory(outDir, "${analysis.appName}_web")
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.coerceAtLeast(128)
        val height = drawable.intrinsicHeight.coerceAtLeast(128)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
