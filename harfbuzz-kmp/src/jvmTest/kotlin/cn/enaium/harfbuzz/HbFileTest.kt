package cn.enaium.harfbuzz

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HbFileTest {
    @Test
    fun blobAndFaceFromFile() {
        val file = File.createTempFile("harfbuzz-kmp-", ".ttf")
        try {
            file.writeBytes(TestFonts.robotoAbc)
            HbBlob.fromFile(file.absolutePath).use { blob ->
                assertEquals(TestFonts.robotoAbc.size, blob.length)
                HbFace.create(blob).use { face ->
                    assertTrue(face.upem > 0)
                    assertEquals(54, face.tableBytes("head")?.size)
                }
            }
            HbFace.fromFile(file.absolutePath).use { face ->
                assertTrue(face.glyphCount > 3)
                assertEquals(0, face.index)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun invalidFilesFailWithoutLeakingHandles() {
        val empty = File.createTempFile("harfbuzz-kmp-empty-", ".ttf")
        try {
            assertFailsWith<IllegalArgumentException> { HbBlob.fromFile(empty.absolutePath) }
            assertFailsWith<IllegalArgumentException> { HbFace.fromFile(empty.absolutePath) }
            assertFailsWith<IllegalArgumentException> { HbBlob.fromFile("${empty.absolutePath}.missing") }
            assertFailsWith<IllegalArgumentException> { HbFace.fromFile("${empty.absolutePath}.missing") }
        } finally {
            empty.delete()
        }
    }
}
