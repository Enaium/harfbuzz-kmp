package cn.enaium.harfbuzz

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HarfBuzzCommonTest {
    private fun <T> withFont(bytes: ByteArray = TestFonts.robotoAbc, block: (HbFace, HbFont) -> T): T =
        HbBlob.fromBytes(bytes).use { blob ->
            HbFace.create(blob).use { face ->
                HbFont.create(face).use { font ->
                    font.setScale(face.upem, face.upem)
                    block(face, font)
                }
            }
        }

    @Test
    fun version() {
        assertTrue(HarfBuzz.versionString.isNotBlank())
        assertTrue(HarfBuzz.versionAtLeast(15, 2, 0))
        assertTrue(HarfBuzz.shapers.isNotEmpty())
        assertTrue("ot" in HarfBuzz.shapers)
    }

    @Test
    fun blobRoundTripAndSubBlob() {
        HbBlob.fromBytes(TestFonts.robotoAbc).use { blob ->
            assertEquals(TestFonts.robotoAbc.size, blob.length)
            assertContentEquals(TestFonts.robotoAbc, blob.toByteArray())
            blob.subBlob(0, 4).use { head ->
                assertEquals(4, head.length)
                assertContentEquals(TestFonts.robotoAbc.copyOfRange(0, 4), head.toByteArray())
            }
            blob.reference().use { reference ->
                assertEquals(blob.length, reference.length)
            }
        }
    }

    @Test
    fun faceTablesAndMetrics() {
        withFont { face, font ->
            assertTrue(face.upem > 0)
            assertTrue(face.glyphCount > 3)
            assertEquals(0, face.index)
            assertTrue(face.hasTable("cmap"))
            assertTrue(face.hasTable("head"))
            val head = assertNotNull(face.tableBytes("head"))
            assertEquals(54, head.size)
            assertNotNull(face.tableBytes(HbTag.fromString("glyf")))
            assertTrue(face.referenceBlob().use { it.length } > 0)
            assertTrue(font.extents.ascender > 0)
            assertTrue(font.scaleX == face.upem)
            assertEquals(font.scaleX, font.scaleY)
        }
    }

    @Test
    fun glyphQueries() {
        withFont { _, font ->
            val a = assertNotNull(font.nominalGlyph('a'.code))
            assertEquals(1, a)
            assertEquals(2, font.nominalGlyph('b'.code))
            assertEquals(null, font.nominalGlyph('Z'.code))
            assertTrue(font.glyphHAdvance(a) > 0)
            assertTrue(font.glyphVAdvance(a) != 0)
            assertNotNull(font.glyphExtents(a))
            assertNotNull(font.glyphHOrigin(a))
            // Name presence depends on the font's post table.
            font.glyphName(a)
        }
    }

    @Test
    fun shapeLatin() {
        withFont { _, font ->
            HbBuffer.create().use { buffer ->
                buffer.addText("abc")
                buffer.guessSegmentProperties()
                assertEquals(HbDirection.LTR, buffer.direction)
                assertEquals(HbTag.fromString("Latn"), buffer.script)
                HarfBuzz.shape(font, buffer)

                val infos = buffer.glyphInfos()
                val positions = buffer.glyphPositions()
                assertEquals(3, buffer.glyphCount)
                assertContentEquals(intArrayOf(1, 2, 3), infos.map { it.codepoint }.toIntArray())
                assertContentEquals(intArrayOf(0, 1, 2), infos.map { it.cluster }.toIntArray())
                assertContentEquals(intArrayOf(1114, 1149, 1072), positions.map { it.xAdvance }.toIntArray())
                assertTrue(positions.all { it.yAdvance == 0 })
                assertTrue(positions.all { it.xOffset == 0 && it.yOffset == 0 })

                val serialized = assertNotNull(buffer.serialize(font))
                assertTrue("serialized=[$serialized]".isNotEmpty() && serialized.isNotEmpty())
            }
        }
    }

    @Test
    fun shapeLigatureFeature() {
        withFont(TestFonts.robotoFi) { _, font ->
            HbBuffer.create().use { buffer ->
                buffer.addText("fi")
                buffer.guessSegmentProperties()
                HarfBuzz.shape(font, buffer, listOf(HbFeature.of("liga")))
                val infos = buffer.glyphInfos()
                val positions = buffer.glyphPositions()
                assertEquals(1, infos.size)
                assertEquals(3, infos[0].codepoint)
                assertEquals(0, infos[0].cluster)
                assertEquals(1134, positions[0].xAdvance)
            }
        }
    }

    @Test
    fun shapeRightToLeft() {
        withFont { _, font ->
            HbBuffer.create().use { buffer ->
                buffer.addText("abc")
                buffer.direction = HbDirection.RTL
                buffer.script = HbTag.fromString("Latn")
                HarfBuzz.shape(font, buffer)
                val infos = buffer.glyphInfos()
                assertContentEquals(intArrayOf(3, 2, 1), infos.map { it.codepoint }.toIntArray())
                assertContentEquals(intArrayOf(2, 1, 0), infos.map { it.cluster }.toIntArray())
            }
        }
    }

    @Test
    fun utf16AndUtf32MatchUtf8() {
        val shapes = withFont { _, font ->
            listOf<(HbBuffer) -> Unit>(
                { it.addText("abc") },
                { it.addUtf16("abc") },
                { it.addUtf32(intArrayOf('a'.code, 'b'.code, 'c'.code)) },
                { it.addCodepoints(intArrayOf('a'.code, 'b'.code, 'c'.code)) },
            ).map { add ->
                HbBuffer.create().use { buffer ->
                    add(buffer)
                    buffer.guessSegmentProperties()
                    HarfBuzz.shape(font, buffer)
                    buffer.glyphInfos().map { it.codepoint to it.cluster } to
                        buffer.glyphPositions().map { listOf(it.xAdvance, it.yAdvance, it.xOffset, it.yOffset) }
                }
            }
        }
        for (index in 1 until shapes.size) {
            assertEquals(shapes[0], shapes[index])
        }
    }

    @Test
    fun absoluteOffsetsAndSerialization() {
        withFont { _, font ->
            HbBuffer.create().use { buffer ->
                buffer.addText("abc", itemOffset = 0, itemLength = 2)
                buffer.guessSegmentProperties()
                HarfBuzz.shape(font, buffer)
                assertEquals(2, buffer.glyphCount)
                val text = assertNotNull(buffer.serialize(font, start = 0, end = 2))
                assertTrue(text.isNotEmpty())
            }
        }
    }

    @Test
    fun featuresAndVariations() {
        val feature = HbFeature.fromString("liga=0")
        assertEquals(HbTag.fromString("liga"), feature.tag)
        assertEquals(0u, feature.value)
        assertEquals("-liga", feature.toString())

        val variation = HbVariation.fromString("wght=700")
        assertEquals(HbTag.fromString("wght"), variation.tag)
        assertEquals(700f, variation.value)
        assertEquals("wght=700", variation.toString())
    }

    @Test
    fun variableFont() {
        withFont(TestFonts.adobeVariable) { _, font ->
            fun advances(): IntArray = HbBuffer.create().use { buffer ->
                buffer.addText("abc")
                buffer.guessSegmentProperties()
                HarfBuzz.shape(font, buffer)
                buffer.glyphPositions().map { it.xAdvance }.toIntArray()
            }

            val default = advances()
            assertContentEquals(intArrayOf(508, 575, 486), default)
            font.setVariation(HbTag.fromString("wght"), 700f)
            assertContentEquals(intArrayOf(531, 617, 513), advances())
            font.setVariations(listOf(HbVariation(HbTag.fromString("wght"), 700f)))
            assertContentEquals(intArrayOf(531, 617, 513), advances())
            font.setVariations(emptyList())
            assertContentEquals(intArrayOf(508, 575, 486), advances())
            assertEquals(700f, HbVariation.fromString("wght=700").value)
        }
    }

    @Test
    fun shapeFullAndPositions() {
        withFont { _, font ->
            HbBuffer.create().use { buffer ->
                buffer.addText("abc")
                buffer.guessSegmentProperties()
                assertTrue(HarfBuzz.shapeFull(font, buffer, shapers = listOf("ot")))
                assertEquals(3, buffer.glyphCount)
                assertTrue(buffer.hasPositions)
            }
        }
    }

    @Test
    fun shapePlan() {
        withFont { face, font ->
            HbShapePlan.create(
                face,
                HbDirection.LTR,
                HbTag.fromString("Latn"),
                language = "en",
            ).use { plan ->
                HbBuffer.create().use { buffer ->
                    buffer.addText("abc")
                    buffer.guessSegmentProperties()
                    assertTrue(plan.execute(font, buffer))
                    assertEquals(3, buffer.glyphCount)
                }
                assertTrue(plan.shaper == null || plan.shaper!!.isNotEmpty())
            }
        }
    }

    @Test
    fun setAndMap() {
        HbSet.of(1, 2, 3).use { set ->
            assertEquals(3, set.size)
            assertTrue(2 in set)
            assertContentEquals(intArrayOf(1, 2, 3), set.toIntArray())
            assertEquals(1, set.min)
            assertEquals(3, set.max)
            set.addRange(10, 12)
            assertEquals(6, set.size)
            assertEquals(10, set.next(3))
            set.remove(2)
            assertTrue(2 !in set)
            HbSet.ofRange(5, 7).use { other ->
                set.union(other)
                assertTrue(5 in set)
                set.intersect(other)
                assertContentEquals(intArrayOf(5, 6, 7), set.toIntArray())
            }
            set.clear()
            assertTrue(set.isEmpty)
        }

        HbMap.create().use { map ->
            map[1] = 10
            map[2] = 20
            assertEquals(2, map.size)
            assertEquals(10, map[1])
            assertTrue(map.containsKey(2))
            assertEquals(setOf(1, 2), map.keys().toSet())
            assertEquals(mapOf(1 to 10, 2 to 20), map.entries())
            map.remove(1)
            assertEquals(1, map.size)
            assertTrue(map.isEmpty.not())
            map.clear()
            assertTrue(map.isEmpty)
        }
    }

    @Test
    fun unsignedSetAndMapValues() {
        val high = 0x80000001u
        HbSet.create().use { set ->
            set.addUnsigned(high)
            assertTrue(set.containsUnsigned(high))
            assertEquals(high, set.minUInt)
            assertEquals(high, set.maxUInt)
            assertEquals(high, set.nextUInt(0u))
            assertContentEquals(UIntArray(1) { high }, set.toUIntArray())
            set.removeUnsigned(high)
            assertTrue(set.isEmpty)
            assertEquals(null, set.minUInt)
        }

        HbMap.create().use { map ->
            map.setUnsigned(high, high + 1u)
            assertEquals(high + 1u, map.getUnsigned(high))
            assertTrue(map.containsKeyUnsigned(high))
            assertContentEquals(UIntArray(1) { high }, map.keysUnsigned())
            assertEquals(mapOf(high to high + 1u), map.entriesUnsigned())
            map.removeUnsigned(high)
            assertTrue(map.isEmpty)
        }
    }

    @Test
    fun unicodeQueries() {
        val latin = HbTag.fromString("Latn")
        assertEquals(latin, HbUnicode.script('a'.code))
        assertEquals("Latn", HbUnicode.scriptTag('a'.code))
        assertEquals(9, HbUnicode.generalCategory('A'.code))
        assertEquals(5, HbUnicode.generalCategory('a'.code))
        assertEquals(230, HbUnicode.combiningClass(0x0301))
        assertEquals(')'.code, HbUnicode.mirroring('('.code))
        assertEquals('á'.code, HbUnicode.compose('a'.code, 0x0301))
        assertContentEquals(intArrayOf('a'.code, 0x0301), assertNotNull(HbUnicode.decompose('á'.code)))
    }

    @Test
    fun deterministicClose() {
        val blob = HbBlob.fromBytes(TestFonts.robotoAbc)
        blob.close()
        blob.close()
        assertFailsWith<IllegalStateException> { blob.length }

        HbBuffer.create().use { buffer ->
            buffer.addText("a")
            buffer.close()
            buffer.close()
            assertFailsWith<IllegalStateException> { buffer.glyphCount }
        }
    }
}
