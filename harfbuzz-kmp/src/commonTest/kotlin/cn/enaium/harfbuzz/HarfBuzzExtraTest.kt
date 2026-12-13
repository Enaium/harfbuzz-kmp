package cn.enaium.harfbuzz

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HarfBuzzExtraTest {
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
    fun nameAndMetrics() {
        withFont { face, font ->
            val entries = face.nameEntries()
            assertTrue(entries.any { it.nameId == HbNameId.FAMILY })
            assertTrue(entries.any { it.language != null })
            assertTrue(assertNotNull(face.nameString(HbNameId.FAMILY)).isNotBlank())
            val utf16 = face.nameUtf16(HbNameId.FAMILY)
            val utf32 = face.nameUtf32(HbNameId.FAMILY)
            assertTrue(utf16.isNotEmpty())
            assertTrue(utf32.isNotEmpty())
            assertTrue(utf16.last() != 0)
            assertTrue(utf32.last() != 0)
            assertEquals(face.nameString(HbNameId.FAMILY), utf16.map { it.toChar() }.toCharArray().concatToString())

            assertEquals(0f, font.ptem())
            font.setPtem(16f)
            assertEquals(16f, font.ptem())
            assertTrue(font.otMetricPosition(HbOtMetricsTag.HORIZONTAL_ASCENDER) != null)
            assertTrue(font.styleValue(HbStyleTag.WEIGHT) > 0f)
        }
    }

    @Test
    fun variableFontData() {
        withFont(TestFonts.adobeVariable) { face, font ->
            assertTrue(face.hasVariationData())
            assertTrue(face.otVarAxes().isNotEmpty())
            assertTrue(face.otVarAxisCount() >= face.otVarAxes().size)
            val axis = face.otVarAxes().first()
            assertNotNull(face.findVarAxis(axis.tag))
            assertTrue(face.otVarNamedInstanceCount() > 0)
            assertTrue(face.otVarNamedInstanceDesignCoords(0).isNotEmpty())
            assertTrue(font.varCoordsDesign().isNotEmpty())
            assertTrue(font.varCoordsNormalized().isNotEmpty())
        }
    }

    @Test
    fun layoutQueries() {
        withFont(TestFonts.adobeVariable) { face, font ->
            val scriptTags = face.otLayoutScriptTags(HbOtLayoutTable.GSUB)
            assertTrue(scriptTags.isNotEmpty())
            assertNotNull(face.otLayoutFindScript(HbOtLayoutTable.GSUB, scriptTags[0]))
            assertTrue(face.otLayoutFeatureTags(HbOtLayoutTable.GPOS).isNotEmpty())
            assertTrue(face.otLayoutLookupCount(HbOtLayoutTable.GPOS) > 0)
            assertTrue(face.hasOtLayoutSubstitution())
            assertTrue(face.hasOtLayoutPositioning())
            face.hasOtLayoutGlyphClasses()
            face.otLayoutGlyphsInClass(HbOtLayoutGlyphClass.BASE_GLYPH).use { }

            val features = face.otLayoutCollectFeatures(HbOtLayoutTable.GPOS)
            assertFalse(features.isEmpty)
            val lookups = face.otLayoutCollectLookups(HbOtLayoutTable.GPOS)
            assertFalse(lookups.isEmpty)
            val featureTags = face.otLayoutFeatureTags(HbOtLayoutTable.GPOS)
            val index = featureTags.indexOf(HbTag.fromString("liga"))
            if (index >= 0) {
                assertTrue(face.otLayoutFeatureLookups(HbOtLayoutTable.GPOS, index).isNotEmpty())
            }
            val latn = scriptTags.indexOf(HbTag.fromString("latn"))
            if (latn >= 0) {
                face.otLayoutLanguageTags(HbOtLayoutTable.GSUB, latn)
                face.otLayoutFeatureIndexes(HbOtLayoutTable.GSUB, latn, 0)
            }
            assertTrue(font.otLayoutLigatureCarets(HbDirection.LTR, 0).isEmpty())
        }
    }

    @Test
    fun subsetInputAndFaceBuilder() {
        HbSubset.input().use { input ->
            assertTrue(input.flags >= 0)
            input.keepEverything()
            input.unicodeSet().use { unicode ->
                unicode.add('a'.code)
            }
            input.glyphSet().use { glyphs ->
                glyphs.add(0)
                glyphs.add(1)
            }
            withFont { face, _ ->
                val subset = assertNotNull(HbSubset.subset(face, input))
                subset.use {
                    assertTrue(it.upem > 0)
                    assertTrue(it.glyphCount > 0)
                    assertTrue(it.hasTable("cmap"))
                }
            }
        }

        withFont { face, _ ->
            val builder = HbFaceBuilder.create()
            builder.use {
                face.tableTags.forEach { tag ->
                    face.tableBytes(tag)?.let { bytes -> builder.addTable(tag, bytes) }
                }
                val built = builder.build()
                built.use {
                    assertEquals(face.upem, it.upem)
                    assertTrue(it.glyphCount > 0)
                }
            }
        }
    }

    @Test
    fun bufferAndCollectionExtras() {
        withFont { _, font ->
            HbBuffer.create().use { buffer ->
                buffer.addText("abc")
                buffer.guessSegmentProperties()
                buffer.reverse()
                buffer.reverseClusters()
                buffer.normalizeGlyphs()
                buffer.invisibleGlyph = 0
                buffer.notFoundGlyph = 0
                assertEquals(3, buffer.glyphCount)
                HbBuffer.create().use { other ->
                    other.addText("de")
                    other.append(buffer)
                    assertEquals(5, other.glyphCount)
                }
            }
            val a = assertNotNull(font.nominalGlyph('a'.code))
            assertNotNull(font.glyphHOrigin(a))
            assertNotNull(font.glyphVOrigin(a))
            val path = font.drawPath(a)
            assertTrue(path.isNotEmpty())
            assertTrue(path.any { it is HbPathCommand.MoveTo })
            assertTrue(path.any { it is HbPathCommand.LineTo || it is HbPathCommand.QuadTo || it is HbPathCommand.CubicTo })
            val point = font.glyphAdvanceForDirection(a, HbDirection.LTR)
            assertEquals(font.glyphHAdvance(a), point.x)
            font.glyphOriginForDirection(a, HbDirection.LTR)
        }

        HbSet.of(1, 2, 3).use { left ->
            HbSet.of(3, 4).use { right ->
                assertTrue(left.intersects(right))
                assertFalse(left.isSubsetOf(right))
                assertTrue(left.copySet().use { it.size } == 3)
                left.symmetricDifference(right)
                assertTrue(left.contains(4))
                assertFalse(left.contains(3))
            }
        }

        HbMap.create().use { left ->
            left.set(1, 2)
            HbMap.create().use { right ->
                right.set(3, 4)
                left.update(right)
                assertEquals(2, left.size)
                assertEquals(4, left.get(3))
                assertEquals(2, left.copyMap().use { it.size })
            }
        }
    }

    @Test
    fun colorPaintTree() {
        withFont(TestFonts.colrV1) { face, font ->
            assertTrue(face.hasColorPaint())
            val ops = font.paintGlyph(1)
            assertTrue(ops.isNotEmpty())
            assertTrue(ops.any { it is HbPaintOp.Color || it is HbPaintOp.FillGlyph || it is HbPaintOp.ColorGlyph })
        }
    }

    @Test
    fun constantValues() {
        assertEquals(HbTag.fromString("cpht"), HbOtMetricsTag.CAP_HEIGHT)
        assertEquals(HbTag.fromString("Slnt"), HbStyleTag.SLANT_RATIO)
        assertEquals(0, HbOtLayoutGlyphClass.UNCLASSIFIED)
        assertEquals(1, HbOtLayoutGlyphClass.BASE_GLYPH)
        assertEquals(4, HbOtLayoutGlyphClass.COMPONENT)
        assertEquals(17, HbMathConstant.SPACE_AFTER_SCRIPT)
        assertEquals(33, HbMathConstant.FRACTION_NUMERATOR_DISPLAY_STYLE_SHIFT_UP)
        assertEquals(55, HbMathConstant.RADICAL_DEGREE_BOTTOM_RAISE_PERCENT)
        assertEquals(0, HbMathKern.TOP_RIGHT)
        assertEquals(3, HbMathKern.BOTTOM_LEFT)
        assertEquals(0x03020104u, HbColor.rgba(1, 2, 3, 4).value)
        assertEquals("ltr", HbDirection.LTR.toStringValue())
        assertEquals("rtl", HbDirection.RTL.toStringValue())
        assertEquals(HbTag.fromString("icfb"), HbOtLayoutBaselineTag.IDEO_FACE_BOTTOM_OR_LEFT)
        assertEquals(HbTag.fromString("ideo"), HbOtLayoutBaselineTag.IDEOGRAPHIC)
    }

    @Test
    fun setPrevious() {
        HbSet.of(10, 20, 30).use { set ->
            assertEquals(20, set.previous(25))
            assertEquals(10, set.previous(20))
            assertNull(set.previous(10))
        }
    }

    @Test
    fun colorAndMathDefaults() {
        val color = HbColor.rgba(1, 2, 3, 4)
        assertEquals(1, color.red)
        assertEquals(2, color.green)
        assertEquals(3, color.blue)
        assertEquals(4, color.alpha)

        withFont { face, font ->
            assertFalse(face.hasColorPalettes())
            assertFalse(face.hasColorLayers())
            assertFalse(face.hasMathData())
            assertFalse(face.hasAatSubstitution())
            assertFalse(face.hasAatPositioning())
            assertFalse(face.hasAatTracking())
            assertTrue(face.aatFeatureTypes().isEmpty())
            assertTrue(font.mathKernings(0, 0).isEmpty())
            font.paintGlyph(0)
        }
    }
}
