package io.github.devinph.timlai

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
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

data class PhotoRecord(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val relativePath: String,
    val mimeType: String?,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val dateTakenMs: Long?,
    val dateAddedS: Long,
    val dateModifiedS: Long,
)

fun <K> ContentResolver.newestPhotos(quotas: Map<K, Int>, groupOf: (Source) -> K): List<PhotoRecord> {
    val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    val columns = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.RELATIVE_PATH,
        MediaStore.Images.Media.MIME_TYPE,
        MediaStore.Images.Media.WIDTH,
        MediaStore.Images.Media.HEIGHT,
        MediaStore.Images.Media.SIZE,
        MediaStore.Images.Media.DATE_TAKEN,
        MediaStore.Images.Media.DATE_ADDED,
        MediaStore.Images.Media.DATE_MODIFIED,
    )
    val args = Bundle().apply {
        putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.Images.Media.DATE_ADDED} DESC")
    }
    val remaining = quotas.toMutableMap()
    val photos = ArrayList<PhotoRecord>(quotas.values.sum())
    query(collection, columns, args, null)?.use { c ->
        val dateTaken = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
        while (remaining.values.any { it > 0 } && c.moveToNext()) {
            val relativePath = c.getString(2).orEmpty()
            val group = groupOf(sourceOf(relativePath))
            val left = remaining[group] ?: 0
            if (left == 0) continue
            remaining[group] = left - 1
            val id = c.getLong(0)
            photos += PhotoRecord(
                id = id,
                uri = ContentUris.withAppendedId(collection, id),
                displayName = c.getString(1).orEmpty(),
                relativePath = relativePath,
                mimeType = c.getString(3),
                width = c.getInt(4),
                height = c.getInt(5),
                sizeBytes = c.getLong(6),
                dateTakenMs = if (c.isNull(dateTaken)) null else c.getLong(dateTaken),
                dateAddedS = c.getLong(8),
                dateModifiedS = c.getLong(9),
            )
        }
    }
    return photos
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
