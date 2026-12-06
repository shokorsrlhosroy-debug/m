package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import com.example.data.model.DeviceResourcesSnapshot

object DeviceResourceMonitor {

    fun capture(context: Context): DeviceResourcesSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(512L)
        val availableRamMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(128L)

        val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val availableStorageMb = stat?.let { (it.availableBytes / (1024L * 1024L)) } ?: 0L
        val totalStorageMb = stat?.let { (it.totalBytes / (1024L * 1024L)) } ?: 0L

        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()

        val recommendedHeapMb = when {
            memInfo.lowMemory || totalRamMb <= 3072L -> 512
            totalRamMb <= 4608L -> 1024
            totalRamMb <= 7168L -> 1536
            else -> 2048
        }
        val recommendedWorkers = when {
            memInfo.lowMemory || totalRamMb <= 3072L -> 1
            cpuCores >= 6 && totalRamMb >= 6144L -> 3
            cpuCores >= 4 -> 2
            else -> 1
        }

        return DeviceResourcesSnapshot(
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            lowMemory = memInfo.lowMemory,
            availableStorageMb = availableStorageMb,
            totalStorageMb = totalStorageMb,
            cpuCores = cpuCores,
            supportedAbis = abis,
            recommendedHeapMb = recommendedHeapMb,
            recommendedWorkers = recommendedWorkers
        )
    }
}
