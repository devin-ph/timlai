package io.github.devinph.timlai

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.SystemClock
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.github.devinph.timlai.core.Source
import io.github.devinph.timlai.core.key
import io.github.devinph.timlai.core.sourceOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class OcrGroup { Screenshot, Saved, Camera }

val ocrQuotas = mapOf(OcrGroup.Screenshot to 100, OcrGroup.Saved to 50, OcrGroup.Camera to 50)

fun ocrGroupOf(source: Source): OcrGroup = when (source) {
    Source.Screenshot -> OcrGroup.Screenshot
    Source.Camera -> OcrGroup.Camera
    is Source.App, Source.Download, Source.Unknown -> OcrGroup.Saved
}

/** Up to 32 MP (about 128 MB as ARGB) decodes at full size; a 64 MP photo is downsampled by 2. */
private const val MAX_DECODED_PIXELS = 32_000_000L

data class OcrSummary(
    val photos: Int,
    val failed: Int,
    val withoutText: Int,
    val firstOcrMs: Long,
    val medianOcrMs: Long,
    val p90OcrMs: Long,
    val medianDecodeMs: Long,
    val totalSeconds: Long,
)

suspend fun runOcr(
    context: Context,
    photos: List<PhotoRecord>,
    device: DeviceInfo,
    onProgress: (Int) -> Unit,
): OcrSummary = withContext(Dispatchers.Default) {
    val dir = File(context.noBackupFilesDir, "ocr").apply { mkdirs() }
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val ocrMs = ArrayList<Long>(photos.size)
    val decodeMs = ArrayList<Long>(photos.size)
    var failed = 0
    var withoutText = 0
    val startedAt = System.currentTimeMillis()
    val started = SystemClock.elapsedRealtime()

    try {
        File(dir, "photos.jsonl").bufferedWriter().use { out ->
            photos.forEachIndexed { index, photo ->
                ensureActive()
                val record = photo.toJson()
                try {
                    val t0 = SystemClock.elapsedRealtimeNanos()
                    val bitmap = decode(context.contentResolver, photo.uri)
                    val t1 = SystemClock.elapsedRealtimeNanos()
                    val text = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
                    val t2 = SystemClock.elapsedRealtimeNanos()
                    decodeMs += (t1 - t0) / 1_000_000
                    ocrMs += (t2 - t1) / 1_000_000
                    if (text.text.isBlank()) withoutText++
                    record
                        .put("decoded_width", bitmap.width)
                        .put("decoded_height", bitmap.height)
                        .put("decode_ms", decodeMs.last())
                        .put("ocr_ms", ocrMs.last())
                        .put("text", text.text)
                        .put("blocks", text.toJson())
                    bitmap.recycle()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed++
                    record.put("error", "${e.javaClass.simpleName}: ${e.message}")
                }
                out.write(record.toString())
                out.newLine()
                onProgress(index + 1)
            }
        }
    } finally {
        recognizer.close()
    }

    val warm = ocrMs.drop(1).sorted()
    val summary = OcrSummary(
        photos = photos.size,
        failed = failed,
        withoutText = withoutText,
        firstOcrMs = ocrMs.firstOrNull() ?: 0,
        medianOcrMs = warm.percentile(0.5),
        p90OcrMs = warm.percentile(0.9),
        medianDecodeMs = decodeMs.sorted().percentile(0.5),
        totalSeconds = (SystemClock.elapsedRealtime() - started) / 1000,
    )
    File(dir, "run.json").writeText(
        JSONObject()
            .put("started_at_ms", startedAt)
            .put("model", device.model)
            .put("android", device.androidRelease)
            .put("sdk", device.sdk)
            .put("total_ram_bytes", device.totalRamBytes)
            .put("ocr_engine", "mlkit text-recognition ${BuildConfig.MLKIT_TEXT_RECOGNITION}")
            .put("max_decoded_pixels", MAX_DECODED_PIXELS)
            .put("selection", JSONObject(ocrQuotas.mapKeys { it.key.name.lowercase() }))
            .put("photos", summary.photos)
            .put("failed", summary.failed)
            .put("without_text", summary.withoutText)
            .put("first_ocr_ms", summary.firstOcrMs)
            .put("median_ocr_ms", summary.medianOcrMs)
            .put("p90_ocr_ms", summary.p90OcrMs)
            .put("median_decode_ms", summary.medianDecodeMs)
            .put("total_seconds", summary.totalSeconds)
            .toString(2)
    )
    summary
}

private fun decode(resolver: ContentResolver, uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val pixels = info.size.width.toLong() * info.size.height
        var sample = 1
        while (pixels / (sample.toLong() * sample) > MAX_DECODED_PIXELS) sample++
        decoder.setTargetSampleSize(sample)
    }

private fun PhotoRecord.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("display_name", displayName)
    .put("relative_path", relativePath)
    .put("source", sourceOf(relativePath).key)
    .put("mime_type", mimeType)
    .put("width", width)
    .put("height", height)
    .put("size_bytes", sizeBytes)
    .put("date_taken_ms", dateTakenMs)
    .put("date_added_s", dateAddedS)
    .put("date_modified_s", dateModifiedS)

private fun Text.toJson() = JSONArray(
    textBlocks.map { block ->
        JSONObject().put(
            "lines",
            JSONArray(
                block.lines.map { line ->
                    JSONObject()
                        .put("text", line.text)
                        .put("box", line.boundingBox?.run { JSONArray(listOf(left, top, right, bottom)) })
                        .put("confidence", line.confidence.toDouble())
                        .put("angle", line.angle.toDouble())
                }
            )
        )
    }
)

private fun List<Long>.percentile(p: Double): Long =
    if (isEmpty()) 0 else this[(size * p).toInt().coerceAtMost(size - 1)]

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
}
