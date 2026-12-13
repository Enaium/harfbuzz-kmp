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

/**
 * JNI bridge for the JVM target. Every member maps 1:1 to a
 * `Java_cn_enaium_harfbuzz_Jni_<name>` function in `jni/jni_harfbuzz.cpp`.
 */
internal object Jni {
    init {
        NativeLoader.load()
    }

    external fun versionString(): String
    external fun versionAtLeast(major: Int, minor: Int, micro: Int): Boolean
    external fun tagFromString(value: String): Int
    external fun tagToString(tag: Int): String
    external fun languageFromString(value: String): Long
    external fun languageToString(language: Long): String
    external fun scriptFromString(value: String): Int
    external fun scriptToString(script: Int): String
    external fun scriptHorizontalDirection(script: Int): Int
    external fun featureFromString(value: String): IntArray?
    external fun featureToString(tag: Int, value: Int, start: Int, end: Int): String
    external fun variationFromString(value: String): IntArray?
    external fun variationToString(tag: Int, value: Float): String

    external fun blobCreate(bytes: ByteArray): Long
    external fun blobCreateFromFile(path: String): Long
    external fun blobReference(blob: Long): Long
    external fun blobDestroy(blob: Long)
    external fun blobLength(blob: Long): Int
    external fun blobData(blob: Long): ByteArray
    external fun blobSubBlob(blob: Long, offset: Int, length: Int): Long

    external fun faceCreate(blob: Long, index: Int): Long
    external fun faceCreateFromFile(path: String, index: Int): Long
    external fun faceReference(face: Long): Long
    external fun faceDestroy(face: Long)
    external fun faceUpem(face: Long): Int
    external fun faceGlyphCount(face: Long): Int
    external fun faceIndex(face: Long): Int
    external fun faceTableTags(face: Long): IntArray
    external fun faceTableData(face: Long, tag: Int): ByteArray?
    external fun faceReferenceBlob(face: Long): Long

    external fun fontCreate(face: Long): Long
    external fun fontCreateSubFont(parent: Long): Long
    external fun fontReference(font: Long): Long
    external fun fontDestroy(font: Long)
    external fun fontGetFace(font: Long): Long
    external fun fontGetParent(font: Long): Long
    external fun fontSetParent(font: Long, parent: Long)
    external fun fontSetScale(font: Long, xScale: Int, yScale: Int)
    external fun fontScaleX(font: Long): Int
    external fun fontScaleY(font: Long): Int
    external fun fontSetPpem(font: Long, xPpem: Int, yPpem: Int)
    external fun fontPpemX(font: Long): Int
    external fun fontPpemY(font: Long): Int
    external fun fontSetVariations(font: Long, packed: IntArray)
    external fun fontSetVariation(font: Long, tag: Int, value: Float)
    external fun fontGetGlyph(font: Long, unicode: Int, variationSelector: Int): Int
    external fun fontGetNominalGlyph(font: Long, unicode: Int): Int
    external fun fontGetVariationGlyph(font: Long, unicode: Int, variationSelector: Int): Int
    external fun fontGetGlyphName(font: Long, glyph: Int, maxLength: Int): String?
    external fun fontGetGlyphFromName(font: Long, name: String): Int
    external fun fontGetGlyphHAdvance(font: Long, glyph: Int): Int
    external fun fontGetGlyphVAdvance(font: Long, glyph: Int): Int
    external fun fontGetGlyphExtents(font: Long, glyph: Int): IntArray?
    external fun fontGetExtents(font: Long): IntArray?
    external fun fontGetGlyphContourPoint(font: Long, glyph: Int, pointIndex: Int): IntArray?
    external fun fontGetGlyphHOrigin(font: Long, glyph: Int): IntArray?
    external fun fontSetSyntheticBold(font: Long, x: Float, y: Float, inPlace: Boolean)
    external fun fontSetSyntheticSlant(font: Long, slant: Float)

    external fun bufferCreate(): Long
    external fun bufferReference(buffer: Long): Long
    external fun bufferDestroy(buffer: Long)
    external fun bufferReset(buffer: Long)
    external fun bufferClearContents(buffer: Long)
    external fun bufferPreAllocate(buffer: Long, size: Int): Boolean
    external fun bufferLength(buffer: Long): Int
    external fun bufferHasPositions(buffer: Long): Boolean
    external fun bufferAddUtf8(buffer: Long, text: ByteArray, offset: Int, length: Int)
    external fun bufferAddUtf16(buffer: Long, text: ShortArray, offset: Int, length: Int)
    external fun bufferAddUtf32(buffer: Long, text: IntArray, offset: Int, length: Int)
    external fun bufferAddCodepoints(buffer: Long, text: IntArray, offset: Int, length: Int)
    external fun bufferSetDirection(buffer: Long, direction: Int)
    external fun bufferGetDirection(buffer: Long): Int
    external fun bufferSetScript(buffer: Long, script: Int)
    external fun bufferGetScript(buffer: Long): Int
    external fun bufferSetLanguage(buffer: Long, language: String)
    external fun bufferGetLanguage(buffer: Long): String?
    external fun bufferSetClusterLevel(buffer: Long, level: Int)
    external fun bufferGetClusterLevel(buffer: Long): Int
    external fun bufferSetFlags(buffer: Long, flags: Int)
    external fun bufferGetFlags(buffer: Long): Int
    external fun bufferSetContentType(buffer: Long, contentType: Int)
    external fun bufferGetContentType(buffer: Long): Int
    external fun bufferSetReplacementCodepoint(buffer: Long, codepoint: Int)
    external fun bufferGetReplacementCodepoint(buffer: Long): Int
    external fun bufferGuessSegmentProperties(buffer: Long)
    external fun bufferGlyphInfos(buffer: Long): IntArray
    external fun bufferGlyphPositions(buffer: Long): IntArray
    external fun bufferSerializeGlyphs(buffer: Long, font: Long, start: Int, end: Int, flags: Int): String?

    external fun shape(font: Long, buffer: Long, features: IntArray)
    external fun shapeFull(font: Long, buffer: Long, features: IntArray, shapers: Array<String>): Boolean
    external fun shapeListShapers(): Array<String>
    external fun shapePlanCreate(
        face: Long,
        direction: Int,
        script: Int,
        language: String?,
        features: IntArray,
        shapers: Array<String>,
        cached: Boolean,
    ): Long

    external fun shapePlanReference(plan: Long): Long
    external fun shapePlanDestroy(plan: Long)
    external fun shapePlanExecute(plan: Long, font: Long, buffer: Long, features: IntArray): Boolean
    external fun shapePlanGetShaper(plan: Long): String?

    external fun setCreate(): Long
    external fun setReference(set: Long): Long
    external fun setDestroy(set: Long)
    external fun setClear(set: Long)
    external fun setInvert(set: Long)
    external fun setInverted(set: Long): Boolean
    external fun setAdd(set: Long, codepoint: Int)
    external fun setAddRange(set: Long, first: Int, last: Int)
    external fun setAddSortedArray(set: Long, values: IntArray)
    external fun setHas(set: Long, codepoint: Int): Boolean
    external fun setDel(set: Long, codepoint: Int)
    external fun setDelRange(set: Long, first: Int, last: Int)
    external fun setPopulation(set: Long): Int
    external fun setMin(set: Long): Int
    external fun setMax(set: Long): Int
    external fun setIsEmpty(set: Long): Boolean
    external fun setNext(set: Long, codepoint: Int): Int
    external fun setUnion(set: Long, other: Long)
    external fun setIntersect(set: Long, other: Long)
    external fun setSubtract(set: Long, other: Long)
    external fun setIterate(set: Long): IntArray
    external fun setEquals(set: Long, other: Long): Boolean

    external fun mapCreate(): Long
    external fun mapReference(map: Long): Long
    external fun mapDestroy(map: Long)
    external fun mapClear(map: Long)
    external fun mapSet(map: Long, key: Int, value: Int)
    external fun mapGet(map: Long, key: Int): Int
    external fun mapHas(map: Long, key: Int): Boolean
    external fun mapDel(map: Long, key: Int)
    external fun mapPopulation(map: Long): Int
    external fun mapIsEmpty(map: Long): Boolean
    external fun mapEquals(map: Long, other: Long): Boolean
    external fun mapEntries(map: Long): IntArray

    external fun unicodeScript(codepoint: Int): Int
    external fun unicodeGeneralCategory(codepoint: Int): Int
    external fun unicodeCombiningClass(codepoint: Int): Int
    external fun unicodeMirroring(codepoint: Int): Int
    external fun unicodeCompose(a: Int, b: Int): Int
    external fun unicodeDecompose(ab: Int): IntArray?

    external fun call(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): Long
    external fun callBuffer(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long, capacity: Int): ByteArray
    external fun callString(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): String?
}
