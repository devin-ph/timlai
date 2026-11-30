package io.github.devinph.timlai.core

sealed interface Source {
    data object Camera : Source
    data object Screenshot : Source
    data class App(val name: String) : Source
    data object Download : Source
    data object Unknown : Source
}

val Source.key: String
    get() = when (this) {
        Source.Camera -> "camera"
        Source.Screenshot -> "screenshot"
        is Source.App -> "app:$name"
        Source.Download -> "download"
        Source.Unknown -> "unknown"
    }

private val appFolders = mapOf(
    "zalo" to "Zalo",
    "messenger" to "Messenger",
    "facebook" to "Facebook",
    "instagram" to "Instagram",
    "telegram" to "Telegram",
)

/** Classifies by MediaStore RELATIVE_PATH, e.g. "DCIM/Camera/" or "Pictures/Zalo/". */
fun sourceOf(relativePath: String?): Source {
    val folders = relativePath.orEmpty().lowercase().split('/').filter { it.isNotEmpty() }
    val app = folders.firstNotNullOfOrNull(appFolders::get)
    return when {
        "screenshots" in folders -> Source.Screenshot
        folders.take(2) == listOf("dcim", "camera") -> Source.Camera
        app != null -> Source.App(app)
        folders.firstOrNull() == "download" -> Source.Download
        else -> Source.Unknown
    }
}
