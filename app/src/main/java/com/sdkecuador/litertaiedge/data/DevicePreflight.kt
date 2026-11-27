package com.sdkecuador.litertaiedge.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs

data class DevicePreflight(
    val supportedAbi: Boolean,
    val enoughStorage: Boolean,
    val lowRamDevice: Boolean,
    val availableBytes: Long,
    val requiredBytes: Long,
    val totalRamBytes: Long,
) {
    val canDownload: Boolean get() = supportedAbi && enoughStorage

    companion object {
        private val packagedAbis = setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
        private const val STORAGE_MARGIN_BYTES = 500_000_000L

        fun check(context: Context, partialBytes: Long = 0, model: GemmaModel = GemmaModel.E2B): DevicePreflight {
            val storage = StatFs(context.filesDir.path)
            val memoryManager = context.getSystemService(ActivityManager::class.java)
            val memory = ActivityManager.MemoryInfo().also(memoryManager::getMemoryInfo)
            val required = (model.bytes - partialBytes.coerceIn(0, model.bytes)) +
                STORAGE_MARGIN_BYTES
            return DevicePreflight(
                supportedAbi = Build.SUPPORTED_ABIS.any(packagedAbis::contains),
                enoughStorage = storage.availableBytes >= required,
                lowRamDevice = memoryManager.isLowRamDevice,
                availableBytes = storage.availableBytes,
                requiredBytes = required,
                totalRamBytes = memory.totalMem,
            )
        }
    }
}
