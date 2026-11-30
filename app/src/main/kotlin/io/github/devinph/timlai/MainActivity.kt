package io.github.devinph.timlai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.devinph.timlai.core.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    LibraryScreen()
                }
            }
        }
    }
}

private data class SourceGroup(val source: Source, val count: Int, val folders: List<FolderCount>)

@Composable
private fun LibraryScreen() {
    val context = LocalContext.current
    var access by remember { mutableStateOf(context.photoAccess()) }
    var scan by remember { mutableIntStateOf(0) }
    fun refresh() {
        access = context.photoAccess()
        scan++
    }

    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose {}
    }
    val requestPhotos = rememberLauncherForActivityResult(RequestMultiplePermissions()) { refresh() }
    val device = remember { context.deviceInfo() }
    val groups by produceState<List<SourceGroup>?>(null, access, scan) {
        value = if (access == PhotoAccess.None) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) { context.contentResolver.countImagesByFolder() }
                .groupBy { it.source }
                .map { (source, folders) ->
                    SourceGroup(source, folders.sumOf { it.count }, folders.sortedByDescending { it.count })
                }
                .sortedByDescending { it.count }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                stringResource(
                    R.string.device_summary,
                    device.model,
                    device.androidRelease,
                    device.sdk,
                    device.totalRamBytes / (1024.0 * 1024 * 1024),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        when (access) {
            PhotoAccess.None -> item {
                PermissionPrompt(R.string.photo_permission_reason, R.string.allow_photos) {
                    requestPhotos.launch(photoPermissions)
                }
            }
            PhotoAccess.Partial -> item {
                PermissionPrompt(R.string.partial_photo_access, R.string.allow_all_photos) {
                    requestPhotos.launch(photoPermissions)
                }
            }
            PhotoAccess.Full -> {}
        }
        if (access != PhotoAccess.None) {
            item { OcrPanel(device) }
        }
        groups?.takeIf { it.isNotEmpty() }?.let { groups ->
            item {
                Text(
                    stringResource(R.string.photo_total, groups.sumOf { it.count }),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(groups, key = { it.source.toString() }) { SourceRow(it) }
        }
    }
}

@Composable
private fun OcrPanel(device: DeviceInfo) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var total by remember { mutableIntStateOf(0) }
    var done by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<OcrSummary?>(null) }

    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            enabled = !running,
            onClick = {
                running = true
                summary = null
                scope.launch {
                    try {
                        val photos = withContext(Dispatchers.IO) {
                            context.contentResolver.newestPhotos(ocrQuotas, ::ocrGroupOf)
                        }
                        total = photos.size
                        done = 0
                        summary = runOcr(context, photos, device) { done = it }
                    } finally {
                        running = false
                    }
                }
            },
        ) {
            Text(
                stringResource(
                    R.string.run_ocr,
                    ocrQuotas.getValue(OcrGroup.Screenshot),
                    ocrQuotas.getValue(OcrGroup.Saved),
                    ocrQuotas.getValue(OcrGroup.Camera),
                )
            )
        }
        if (running && total > 0) {
            LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.ocr_progress, done, total))
        }
        summary?.let {
            Text(
                stringResource(
                    R.string.ocr_summary,
                    it.photos,
                    it.failed,
                    it.withoutText,
                    it.medianOcrMs,
                    it.p90OcrMs,
                    it.firstOcrMs,
                    it.medianDecodeMs,
                    it.totalSeconds,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PermissionPrompt(reason: Int, action: Int, onClick: () -> Unit) {
    Text(stringResource(reason), style = MaterialTheme.typography.bodyLarge)
    Button(onClick = onClick, modifier = Modifier.padding(top = 8.dp)) {
        Text(stringResource(action))
    }
}

@Composable
private fun SourceRow(group: SourceGroup) {
    CountRow(sourceName(group.source), group.count, MaterialTheme.typography.titleMedium)
    group.folders.forEach { folder ->
        CountRow(
            folder.relativePath.ifEmpty { "/" },
            folder.count,
            MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            Modifier.padding(start = 16.dp),
        )
    }
}

@Composable
private fun CountRow(
    label: String,
    count: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = style, modifier = Modifier.weight(1f))
        Text(count.toString(), style = style, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun sourceName(source: Source): String = when (source) {
    Source.Camera -> stringResource(R.string.source_camera)
    Source.Screenshot -> stringResource(R.string.source_screenshot)
    Source.Download -> stringResource(R.string.source_download)
    Source.Unknown -> stringResource(R.string.source_unknown)
    is Source.App -> source.name
}
