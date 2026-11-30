package io.github.devinph.timlai

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import io.github.devinph.timlai.core.Source
import io.github.devinph.timlai.core.sourceOf

data class FolderCount(val relativePath: String, val source: Source, val count: Int)

fun ContentResolver.countImagesByFolder(): List<FolderCount> {
    val counts = HashMap<String, Int>()
    query(
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL),
        arrayOf(MediaStore.Images.Media.RELATIVE_PATH),
        null,
        null,
        null,
    )?.use { cursor ->
        val column = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)
        while (cursor.moveToNext()) {
            counts.merge(cursor.getString(column).orEmpty(), 1, Int::plus)
        }
    }
    return counts.map { (path, count) -> FolderCount(path, sourceOf(path), count) }
}

data class DeviceInfo(
    val model: String,
    val androidRelease: String,
    val sdk: Int,
    val totalRamBytes: Long,
)

fun Context.deviceInfo(): DeviceInfo {
    val memory = ActivityManager.MemoryInfo()
    getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
    return DeviceInfo(Build.MODEL, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, memory.totalMem)
}
