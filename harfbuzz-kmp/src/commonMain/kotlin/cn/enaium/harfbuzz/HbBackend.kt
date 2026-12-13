/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.harfbuzz

internal data class HbVariationData(val tag: Int, val value: Float)

/**
 * Minimal operation set implemented by each runtime (JNI, Kotlin/Native
 * cinterop, wasm). Handles are opaque native pointers; 0 means null.
 */
internal interface HbBackend {
    val versionString: String

    fun versionAtLeast(major: Int, minor: Int, micro: Int): Boolean

    fun tagFromString(value: String): Int
    fun tagToString(tag: Int): String

    fun languageFromString(value: String): Long
    fun languageToString(language: Long): String

    fun scriptFromString(value: String): Int
    fun scriptToString(script: Int): String
    fun scriptHorizontalDirection(script: Int): Int

    fun featureFromString(value: String): IntArray?
    fun featureToString(tag: Int, value: Int, start: Int, end: Int): String

    fun variationFromString(value: String): HbVariationData?
    fun variationToString(tag: Int, value: Float): String

    // ==================== blob ====================

    fun blobCreate(bytes: ByteArray): Long
    fun blobCreateFromFile(path: String): Long
    fun blobReference(blob: Long): Long
    fun blobDestroy(blob: Long)
    fun blobLength(blob: Long): Int
    fun blobData(blob: Long): ByteArray
    fun blobSubBlob(blob: Long, offset: Int, length: Int): Long

    // ==================== face ====================

    fun faceCreate(blob: Long, index: Int): Long
    fun faceCreateFromFile(path: String, index: Int): Long
    fun faceReference(face: Long): Long
    fun faceDestroy(face: Long)
    fun faceUpem(face: Long): Int
    fun faceGlyphCount(face: Long): Int
    fun faceIndex(face: Long): Int
    fun faceTableTags(face: Long): IntArray
    fun faceTableData(face: Long, tag: Int): ByteArray?
    fun faceReferenceBlob(face: Long): Long

    // ==================== font ====================

    fun fontCreate(face: Long): Long
    fun fontCreateSubFont(parent: Long): Long
    fun fontReference(font: Long): Long
    fun fontDestroy(font: Long)
    fun fontGetFace(font: Long): Long
    fun fontGetParent(font: Long): Long
    fun fontSetParent(font: Long, parent: Long)
    fun fontSetScale(font: Long, xScale: Int, yScale: Int)
    fun fontScaleX(font: Long): Int
    fun fontScaleY(font: Long): Int
    fun fontSetPpem(font: Long, xPpem: Int, yPpem: Int)
    fun fontPpemX(font: Long): Int
    fun fontPpemY(font: Long): Int
    fun fontSetVariations(font: Long, packed: IntArray)
    fun fontSetVariation(font: Long, tag: Int, value: Float)
    fun fontGetGlyph(font: Long, unicode: Int, variationSelector: Int): Int
    fun fontGetNominalGlyph(font: Long, unicode: Int): Int
    fun fontGetVariationGlyph(font: Long, unicode: Int, variationSelector: Int): Int
    fun fontGetGlyphName(font: Long, glyph: Int, maxLength: Int): String?
    fun fontGetGlyphFromName(font: Long, name: String): Int
    fun fontGetGlyphHAdvance(font: Long, glyph: Int): Int
    fun fontGetGlyphVAdvance(font: Long, glyph: Int): Int
    fun fontGetGlyphExtents(font: Long, glyph: Int): IntArray?
    fun fontGetExtents(font: Long): IntArray?
    fun fontGetGlyphContourPoint(font: Long, glyph: Int, pointIndex: Int): IntArray?
    fun fontGetGlyphHOrigin(font: Long, glyph: Int): IntArray?
    fun fontSetSyntheticBold(font: Long, x: Float, y: Float, inPlace: Boolean)
    fun fontSetSyntheticSlant(font: Long, slant: Float)

    // ==================== buffer ====================

    fun bufferCreate(): Long
    fun bufferReference(buffer: Long): Long
    fun bufferDestroy(buffer: Long)
    fun bufferReset(buffer: Long)
    fun bufferClearContents(buffer: Long)
    fun bufferPreAllocate(buffer: Long, size: Int): Boolean
    fun bufferLength(buffer: Long): Int
    fun bufferHasPositions(buffer: Long): Boolean
    fun bufferAddUtf8(buffer: Long, text: ByteArray, offset: Int, length: Int)
    fun bufferAddUtf16(buffer: Long, text: ShortArray, offset: Int, length: Int)
    fun bufferAddUtf32(buffer: Long, text: IntArray, offset: Int, length: Int)
    fun bufferAddCodepoints(buffer: Long, text: IntArray, offset: Int, length: Int)
    fun bufferSetDirection(buffer: Long, direction: Int)
    fun bufferGetDirection(buffer: Long): Int
    fun bufferSetScript(buffer: Long, script: Int)
    fun bufferGetScript(buffer: Long): Int
    fun bufferSetLanguage(buffer: Long, language: String)
    fun bufferGetLanguage(buffer: Long): String?
    fun bufferSetClusterLevel(buffer: Long, level: Int)
    fun bufferGetClusterLevel(buffer: Long): Int
    fun bufferSetFlags(buffer: Long, flags: Int)
    fun bufferGetFlags(buffer: Long): Int
    fun bufferSetContentType(buffer: Long, contentType: Int)
    fun bufferGetContentType(buffer: Long): Int
    fun bufferSetReplacementCodepoint(buffer: Long, codepoint: Int)
    fun bufferGetReplacementCodepoint(buffer: Long): Int
    fun bufferGuessSegmentProperties(buffer: Long)
    fun bufferGlyphInfos(buffer: Long): IntArray
    fun bufferGlyphPositions(buffer: Long): IntArray
    fun bufferSerializeGlyphs(
        buffer: Long,
        font: Long,
        start: Int,
        end: Int,
        flags: Int,
    ): String?

    // ==================== shaping ====================

    fun shape(font: Long, buffer: Long, features: IntArray)
    fun shapeFull(font: Long, buffer: Long, features: IntArray, shapers: Array<String>): Boolean
    fun shapeListShapers(): Array<String>
    fun shapePlanCreate(
        face: Long,
        direction: Int,
        script: Int,
        language: String?,
        features: IntArray,
        shapers: Array<String>,
        cached: Boolean,
    ): Long

    fun shapePlanReference(plan: Long): Long
    fun shapePlanDestroy(plan: Long)
    fun shapePlanExecute(plan: Long, font: Long, buffer: Long, features: IntArray): Boolean
    fun shapePlanGetShaper(plan: Long): String?

    // ==================== set ====================

    fun setCreate(): Long
    fun setReference(set: Long): Long
    fun setDestroy(set: Long)
    fun setClear(set: Long)
    fun setInvert(set: Long)
    fun setInverted(set: Long): Boolean
    fun setAdd(set: Long, codepoint: Int)
    fun setAddRange(set: Long, first: Int, last: Int)
    fun setAddSortedArray(set: Long, values: IntArray)
    fun setHas(set: Long, codepoint: Int): Boolean
    fun setDel(set: Long, codepoint: Int)
    fun setDelRange(set: Long, first: Int, last: Int)
    fun setPopulation(set: Long): Int
    fun setMin(set: Long): Int
    fun setMax(set: Long): Int
    fun setIsEmpty(set: Long): Boolean
    fun setNext(set: Long, codepoint: Int): Int
    fun setUnion(set: Long, other: Long)
    fun setIntersect(set: Long, other: Long)
    fun setSubtract(set: Long, other: Long)
    fun setIterate(set: Long): IntArray
    fun setEquals(set: Long, other: Long): Boolean

    // ==================== map ====================

    fun mapCreate(): Long
    fun mapReference(map: Long): Long
    fun mapDestroy(map: Long)
    fun mapClear(map: Long)
    fun mapSet(map: Long, key: Int, value: Int)
    fun mapGet(map: Long, key: Int): Int
    fun mapHas(map: Long, key: Int): Boolean
    fun mapDel(map: Long, key: Int)
    fun mapPopulation(map: Long): Int
    fun mapIsEmpty(map: Long): Boolean
    fun mapEquals(map: Long, other: Long): Boolean
    fun mapEntries(map: Long): IntArray

    // ==================== unicode ====================

    fun unicodeScript(codepoint: Int): Int
    fun unicodeGeneralCategory(codepoint: Int): Int
    fun unicodeCombiningClass(codepoint: Int): Int
    fun unicodeMirroring(codepoint: Int): Int
    fun unicodeCompose(a: Int, b: Int): Int?
    fun unicodeDecompose(ab: Int): IntArray?

    // ==================== generic extension dispatcher ====================

    fun call(op: String, a0: Long = 0, a1: Long = 0, a2: Long = 0, a3: Long = 0, a4: Long = 0): Long
    fun callBuffer(op: String, a0: Long = 0, a1: Long = 0, a2: Long = 0, a3: Long = 0, a4: Long = 0, capacity: Int = 64): ByteArray
    fun callString(op: String, a0: Long = 0, a1: Long = 0, a2: Long = 0, a3: Long = 0, a4: Long = 0): String?
}

internal expect fun createHbBackend(): HbBackend

internal fun packFeatures(features: List<HbFeature>): IntArray {
    if (features.isEmpty()) return IntArray(0)
    val packed = IntArray(features.size * 4)
    features.forEachIndexed { index, feature ->
        packed[index * 4] = feature.tag
        packed[index * 4 + 1] = feature.value.toInt()
        packed[index * 4 + 2] = feature.start.toInt()
        packed[index * 4 + 3] = feature.end.toInt()
    }
    return packed
}

internal fun packVariations(variations: List<HbVariation>): IntArray {
    if (variations.isEmpty()) return IntArray(0)
    val packed = IntArray(variations.size * 2)
    variations.forEachIndexed { index, variation ->
        packed[index * 2] = variation.tag
        packed[index * 2 + 1] = variation.value.toRawBits()
    }
    return packed
}
