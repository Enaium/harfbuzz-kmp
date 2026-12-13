package cn.enaium.harfbuzz.example

import cn.enaium.harfbuzz.HarfBuzz
import cn.enaium.harfbuzz.HbBlob
import cn.enaium.harfbuzz.HbBuffer
import cn.enaium.harfbuzz.HbDirection
import cn.enaium.harfbuzz.HbFace
import cn.enaium.harfbuzz.HbFeature
import cn.enaium.harfbuzz.HbFont
import cn.enaium.harfbuzz.HbMap
import cn.enaium.harfbuzz.HbSet
import cn.enaium.harfbuzz.HbShapePlan
import cn.enaium.harfbuzz.HbTag
import cn.enaium.harfbuzz.HbUnicode
import cn.enaium.harfbuzz.HbVariation
import cn.enaium.harfbuzz.HbSubset
import cn.enaium.harfbuzz.HbOtLayoutTable
import cn.enaium.harfbuzz.nameEntries
import cn.enaium.harfbuzz.nameString
import cn.enaium.harfbuzz.otLayoutFeatureTags
import cn.enaium.harfbuzz.otLayoutLookupCount
import cn.enaium.harfbuzz.otVarAxes
import cn.enaium.harfbuzz.varCoordsDesign
import cn.enaium.harfbuzz.ptem
import cn.enaium.harfbuzz.collectUnicodes
import cn.enaium.harfbuzz.hasVariationData

private fun <T> withFont(bytes: ByteArray, block: (HbFace, HbFont) -> T): T =
    HbBlob.fromBytes(bytes).use { blob ->
        HbFace.create(blob).use { face ->
            HbFont.create(face).use { font ->
                font.setScale(face.upem, face.upem)
                block(face, font)
            }
        }
    }

private fun advances(font: HbFont, text: String): IntArray = HbBuffer.create().use { buffer ->
    buffer.addText(text)
    buffer.guessSegmentProperties()
    HarfBuzz.shape(font, buffer)
    buffer.glyphPositions().map { it.xAdvance }.toIntArray()
}

/** Runtime self-check used by every platform example/CI run. */
fun runSelfCheck() {
    println("self-check: version")
    check(HarfBuzz.versionAtLeast(15, 2, 0)) { HarfBuzz.versionString }
    check("ot" in HarfBuzz.shapers) { HarfBuzz.shapers.toString() }

    println("self-check: latin")
    withFont(ExampleFont.robotoAbc) { face, font ->
        check(face.upem > 0)
        check(face.hasTable("cmap") && face.hasTable("head"))
        check(face.tableBytes("head")?.size == 54)
        check(font.nominalGlyph('a'.code) == 1)
        check(advances(font, "abc").contentEquals(intArrayOf(1114, 1149, 1072)))
        check(font.extents.ascender > 0)

        HbBuffer.create().use { buffer ->
            buffer.addText("abc")
            buffer.guessSegmentProperties()
            check(HarfBuzz.shapeFull(font, buffer, shapers = listOf("ot")))
            check(buffer.hasPositions)
        }

        HbBuffer.create().use { buffer ->
            buffer.addText("abc")
            buffer.direction = HbDirection.RTL
            buffer.script = HbTag.fromString("Latn")
            HarfBuzz.shape(font, buffer)
            check(buffer.glyphInfos().map { it.codepoint }.toIntArray().contentEquals(intArrayOf(3, 2, 1)))
            check(buffer.glyphInfos().map { it.cluster }.toIntArray().contentEquals(intArrayOf(2, 1, 0)))
        }

        HbShapePlan.create(face, HbDirection.LTR, HbTag.fromString("Latn"), language = "en").use { plan ->
            HbBuffer.create().use { buffer ->
                buffer.addText("abc")
                buffer.guessSegmentProperties()
                check(plan.execute(font, buffer))
                check(buffer.glyphCount == 3)
            }
        }
    }

    println("self-check: ligature")
    withFont(ExampleFont.robotoFi) { _, font ->
        HbBuffer.create().use { buffer ->
            buffer.addText("fi")
            buffer.guessSegmentProperties()
            HarfBuzz.shape(font, buffer, listOf(HbFeature.of("liga")))
            check(buffer.glyphCount == 1)
            check(buffer.glyphInfos()[0].codepoint == 3)
            check(buffer.glyphPositions()[0].xAdvance == 1134)
            check(buffer.serialize(font)?.isNotEmpty() == true)
        }
    }

    println("self-check: variations")
    withFont(ExampleFont.adobeVariable) { _, font ->
        check(advances(font, "abc").contentEquals(intArrayOf(508, 575, 486)))
        font.setVariations(listOf(HbVariation(HbTag.fromString("wght"), 700f)))
        check(advances(font, "abc").contentEquals(intArrayOf(531, 617, 513)))
    }

    println("self-check: extended api")
    withFont(ExampleFont.robotoAbc) { face, font ->
        check(face.nameEntries().isNotEmpty())
        check(face.nameString(1)?.isNotBlank() == true)
        check(font.ptem() == 0f)
        check(face.collectUnicodes().use { 'a'.code in it })
        HbSubset.input().use { input ->
            input.keepEverything()
            val subset = checkNotNull(HbSubset.subset(face, input))
            subset.use { check(it.upem == face.upem) }
        }
    }
    withFont(ExampleFont.adobeVariable) { face, font ->
        check(face.hasVariationData())
        check(face.otVarAxes().isNotEmpty())
        check(font.varCoordsDesign().isNotEmpty())
        check(face.otLayoutFeatureTags(HbOtLayoutTable.GPOS).isNotEmpty())
        check(face.otLayoutLookupCount(HbOtLayoutTable.GPOS) > 0)
    }

    println("self-check: feature")
    check(HbFeature.fromString("liga=0").tag == HbTag.fromString("liga"))
    check(HbFeature.fromString("liga=0").value == 0u)
    check(HbVariation.fromString("wght=700").value == 700f)

    println("self-check: set")
    val high = 0x80000001u
    HbSet.create().use { set ->
        set.addUnsigned(high)
        check(set.containsUnsigned(high))
        check(set.minUInt == high && set.maxUInt == high)
        check(set.nextUInt(0u) == high)
        check(set.toUIntArray().contentEquals(UIntArray(1) { high }))
    }
    HbMap.create().use { map ->
        map.setUnsigned(high, high + 1u)
        check(map.getUnsigned(high) == high + 1u)
        check(map.keysUnsigned().contentEquals(UIntArray(1) { high }))
    }

    HbSet.of(1, 2, 3).use { set ->
        check(set.size == 3 && 2 in set)
        check(set.toIntArray().contentEquals(intArrayOf(1, 2, 3)))
        set.addRange(10, 12)
        check(set.next(3) == 10)
        set.remove(2)
        check(2 !in set)
    }

    println("self-check: map")
    HbMap.create().use { map ->
        map[1] = 10
        map[2] = 20
        check(map.size == 2 && map[1] == 10 && map.containsKey(2))
        check(map.keys().toSet() == setOf(1, 2))
    }

    println("self-check: unicode")
    check(HbUnicode.script('a'.code) == HbTag.fromString("Latn"))
    check(HbUnicode.generalCategory('A'.code) == 9)
    check(HbUnicode.combiningClass(0x0301) == 230)
    check(HbUnicode.mirroring('('.code) == ')'.code)
    check(HbUnicode.compose('a'.code, 0x0301) == 'á'.code)
    check(HbUnicode.decompose('á'.code)?.contentEquals(intArrayOf('a'.code, 0x0301)) == true)

    println("harfbuzz-kmp self-check passed on ${HarfBuzz.versionString}")
}
