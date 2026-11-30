package io.github.devinph.timlai.core

import kotlin.test.Test
import kotlin.test.assertEquals

class SourceTest {
    @Test
    fun cameraFolder() {
        assertEquals(Source.Camera, sourceOf("DCIM/Camera/"))
    }

    @Test
    fun screenshotFoldersUnderDcimAndPictures() {
        assertEquals(Source.Screenshot, sourceOf("DCIM/Screenshots/"))
        assertEquals(Source.Screenshot, sourceOf("Pictures/Screenshots/"))
    }

    @Test
    fun appFolderIgnoresCase() {
        assertEquals(Source.App("Zalo"), sourceOf("Pictures/Zalo/"))
        assertEquals(Source.App("Zalo"), sourceOf("Pictures/ZALO/"))
        assertEquals(Source.App("Messenger"), sourceOf("Pictures/Messenger/"))
    }

    @Test
    fun appFolderInsideDownloadCountsAsApp() {
        assertEquals(Source.App("Zalo"), sourceOf("Download/Zalo/"))
        assertEquals(Source.Download, sourceOf("Download/"))
    }

    @Test
    fun folderNameMustMatchWholeSegment() {
        assertEquals(Source.Unknown, sourceOf("Pictures/Zalo Backup/"))
        assertEquals(Source.Unknown, sourceOf("DCIM/Camera2/"))
    }

    @Test
    fun missingOrUnrecognizedPath() {
        assertEquals(Source.Unknown, sourceOf(null))
        assertEquals(Source.Unknown, sourceOf(""))
        assertEquals(Source.Unknown, sourceOf("Pictures/Album/"))
    }
}
