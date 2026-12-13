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

private object JvmBackend : HbBackend {
    init {
        Jni.versionString()
    }

    override val versionString: String get() = Jni.versionString()

    override fun versionAtLeast(major: Int, minor: Int, micro: Int): Boolean =
        Jni.versionAtLeast(major, minor, micro)

    override fun tagFromString(value: String): Int = Jni.tagFromString(value)
    override fun tagToString(tag: Int): String = Jni.tagToString(tag)
    override fun languageFromString(value: String): Long = Jni.languageFromString(value)
    override fun languageToString(language: Long): String = Jni.languageToString(language)
    override fun scriptFromString(value: String): Int = Jni.scriptFromString(value)
    override fun scriptToString(script: Int): String = Jni.scriptToString(script)
    override fun scriptHorizontalDirection(script: Int): Int = Jni.scriptHorizontalDirection(script)

    override fun featureFromString(value: String): IntArray? = Jni.featureFromString(value)
    override fun featureToString(tag: Int, value: Int, start: Int, end: Int): String =
        Jni.featureToString(tag, value, start, end)

    override fun variationFromString(value: String): HbVariationData? {
        val data = Jni.variationFromString(value) ?: return null
        return HbVariationData(data[0], Float.fromBits(data[1]))
    }

    override fun variationToString(tag: Int, value: Float): String = Jni.variationToString(tag, value)

    override fun blobCreate(bytes: ByteArray): Long = Jni.blobCreate(bytes)
    override fun blobCreateFromFile(path: String): Long = Jni.blobCreateFromFile(path)
    override fun blobReference(blob: Long): Long = Jni.blobReference(blob)
    override fun blobDestroy(blob: Long) = Jni.blobDestroy(blob)
    override fun blobLength(blob: Long): Int = Jni.blobLength(blob)
    override fun blobData(blob: Long): ByteArray = Jni.blobData(blob)
    override fun blobSubBlob(blob: Long, offset: Int, length: Int): Long = Jni.blobSubBlob(blob, offset, length)

    override fun faceCreate(blob: Long, index: Int): Long = Jni.faceCreate(blob, index)
    override fun faceCreateFromFile(path: String, index: Int): Long = Jni.faceCreateFromFile(path, index)
    override fun faceReference(face: Long): Long = Jni.faceReference(face)
    override fun faceDestroy(face: Long) = Jni.faceDestroy(face)
    override fun faceUpem(face: Long): Int = Jni.faceUpem(face)
    override fun faceGlyphCount(face: Long): Int = Jni.faceGlyphCount(face)
    override fun faceIndex(face: Long): Int = Jni.faceIndex(face)
    override fun faceTableTags(face: Long): IntArray = Jni.faceTableTags(face)
    override fun faceTableData(face: Long, tag: Int): ByteArray? = Jni.faceTableData(face, tag)
    override fun faceReferenceBlob(face: Long): Long = Jni.faceReferenceBlob(face)

    override fun fontCreate(face: Long): Long = Jni.fontCreate(face)
    override fun fontCreateSubFont(parent: Long): Long = Jni.fontCreateSubFont(parent)
    override fun fontReference(font: Long): Long = Jni.fontReference(font)
    override fun fontDestroy(font: Long) = Jni.fontDestroy(font)
    override fun fontGetFace(font: Long): Long = Jni.fontGetFace(font)
    override fun fontGetParent(font: Long): Long = Jni.fontGetParent(font)
    override fun fontSetParent(font: Long, parent: Long) = Jni.fontSetParent(font, parent)
    override fun fontSetScale(font: Long, xScale: Int, yScale: Int) = Jni.fontSetScale(font, xScale, yScale)
    override fun fontScaleX(font: Long): Int = Jni.fontScaleX(font)
    override fun fontScaleY(font: Long): Int = Jni.fontScaleY(font)
    override fun fontSetPpem(font: Long, xPpem: Int, yPpem: Int) = Jni.fontSetPpem(font, xPpem, yPpem)
    override fun fontPpemX(font: Long): Int = Jni.fontPpemX(font)
    override fun fontPpemY(font: Long): Int = Jni.fontPpemY(font)
    override fun fontSetVariations(font: Long, packed: IntArray) = Jni.fontSetVariations(font, packed)
    override fun fontSetVariation(font: Long, tag: Int, value: Float) = Jni.fontSetVariation(font, tag, value)
    override fun fontGetGlyph(font: Long, unicode: Int, variationSelector: Int): Int =
        Jni.fontGetGlyph(font, unicode, variationSelector)
    override fun fontGetNominalGlyph(font: Long, unicode: Int): Int = Jni.fontGetNominalGlyph(font, unicode)
    override fun fontGetVariationGlyph(font: Long, unicode: Int, variationSelector: Int): Int =
        Jni.fontGetVariationGlyph(font, unicode, variationSelector)
    override fun fontGetGlyphName(font: Long, glyph: Int, maxLength: Int): String? =
        Jni.fontGetGlyphName(font, glyph, maxLength)
    override fun fontGetGlyphFromName(font: Long, name: String): Int = Jni.fontGetGlyphFromName(font, name)
    override fun fontGetGlyphHAdvance(font: Long, glyph: Int): Int = Jni.fontGetGlyphHAdvance(font, glyph)
    override fun fontGetGlyphVAdvance(font: Long, glyph: Int): Int = Jni.fontGetGlyphVAdvance(font, glyph)
    override fun fontGetGlyphExtents(font: Long, glyph: Int): IntArray? = Jni.fontGetGlyphExtents(font, glyph)
    override fun fontGetExtents(font: Long): IntArray? = Jni.fontGetExtents(font)
    override fun fontGetGlyphContourPoint(font: Long, glyph: Int, pointIndex: Int): IntArray? =
        Jni.fontGetGlyphContourPoint(font, glyph, pointIndex)
    override fun fontGetGlyphHOrigin(font: Long, glyph: Int): IntArray? = Jni.fontGetGlyphHOrigin(font, glyph)
    override fun fontSetSyntheticBold(font: Long, x: Float, y: Float, inPlace: Boolean) =
        Jni.fontSetSyntheticBold(font, x, y, inPlace)
    override fun fontSetSyntheticSlant(font: Long, slant: Float) = Jni.fontSetSyntheticSlant(font, slant)

    override fun bufferCreate(): Long = Jni.bufferCreate()
    override fun bufferReference(buffer: Long): Long = Jni.bufferReference(buffer)
    override fun bufferDestroy(buffer: Long) = Jni.bufferDestroy(buffer)
    override fun bufferReset(buffer: Long) = Jni.bufferReset(buffer)
    override fun bufferClearContents(buffer: Long) = Jni.bufferClearContents(buffer)
    override fun bufferPreAllocate(buffer: Long, size: Int): Boolean = Jni.bufferPreAllocate(buffer, size)
    override fun bufferLength(buffer: Long): Int = Jni.bufferLength(buffer)
    override fun bufferHasPositions(buffer: Long): Boolean = Jni.bufferHasPositions(buffer)
    override fun bufferAddUtf8(buffer: Long, text: ByteArray, offset: Int, length: Int) =
        Jni.bufferAddUtf8(buffer, text, offset, length)
    override fun bufferAddUtf16(buffer: Long, text: ShortArray, offset: Int, length: Int) =
        Jni.bufferAddUtf16(buffer, text, offset, length)
    override fun bufferAddUtf32(buffer: Long, text: IntArray, offset: Int, length: Int) =
        Jni.bufferAddUtf32(buffer, text, offset, length)
    override fun bufferAddCodepoints(buffer: Long, text: IntArray, offset: Int, length: Int) =
        Jni.bufferAddCodepoints(buffer, text, offset, length)
    override fun bufferSetDirection(buffer: Long, direction: Int) = Jni.bufferSetDirection(buffer, direction)
    override fun bufferGetDirection(buffer: Long): Int = Jni.bufferGetDirection(buffer)
    override fun bufferSetScript(buffer: Long, script: Int) = Jni.bufferSetScript(buffer, script)
    override fun bufferGetScript(buffer: Long): Int = Jni.bufferGetScript(buffer)
    override fun bufferSetLanguage(buffer: Long, language: String) = Jni.bufferSetLanguage(buffer, language)
    override fun bufferGetLanguage(buffer: Long): String? = Jni.bufferGetLanguage(buffer)
    override fun bufferSetClusterLevel(buffer: Long, level: Int) = Jni.bufferSetClusterLevel(buffer, level)
    override fun bufferGetClusterLevel(buffer: Long): Int = Jni.bufferGetClusterLevel(buffer)
    override fun bufferSetFlags(buffer: Long, flags: Int) = Jni.bufferSetFlags(buffer, flags)
    override fun bufferGetFlags(buffer: Long): Int = Jni.bufferGetFlags(buffer)
    override fun bufferSetContentType(buffer: Long, contentType: Int) = Jni.bufferSetContentType(buffer, contentType)
    override fun bufferGetContentType(buffer: Long): Int = Jni.bufferGetContentType(buffer)
    override fun bufferSetReplacementCodepoint(buffer: Long, codepoint: Int) =
        Jni.bufferSetReplacementCodepoint(buffer, codepoint)
    override fun bufferGetReplacementCodepoint(buffer: Long): Int = Jni.bufferGetReplacementCodepoint(buffer)
    override fun bufferGuessSegmentProperties(buffer: Long) = Jni.bufferGuessSegmentProperties(buffer)
    override fun bufferGlyphInfos(buffer: Long): IntArray = Jni.bufferGlyphInfos(buffer)
    override fun bufferGlyphPositions(buffer: Long): IntArray = Jni.bufferGlyphPositions(buffer)
    override fun bufferSerializeGlyphs(buffer: Long, font: Long, start: Int, end: Int, flags: Int): String? =
        Jni.bufferSerializeGlyphs(buffer, font, start, end, flags)

    override fun shape(font: Long, buffer: Long, features: IntArray) = Jni.shape(font, buffer, features)
    override fun shapeFull(font: Long, buffer: Long, features: IntArray, shapers: Array<String>): Boolean =
        Jni.shapeFull(font, buffer, features, shapers)
    override fun shapeListShapers(): Array<String> = Jni.shapeListShapers()
    override fun shapePlanCreate(
        face: Long,
        direction: Int,
        script: Int,
        language: String?,
        features: IntArray,
        shapers: Array<String>,
        cached: Boolean,
    ): Long = Jni.shapePlanCreate(face, direction, script, language, features, shapers, cached)
    override fun shapePlanReference(plan: Long): Long = Jni.shapePlanReference(plan)
    override fun shapePlanDestroy(plan: Long) = Jni.shapePlanDestroy(plan)
    override fun shapePlanExecute(plan: Long, font: Long, buffer: Long, features: IntArray): Boolean =
        Jni.shapePlanExecute(plan, font, buffer, features)
    override fun shapePlanGetShaper(plan: Long): String? = Jni.shapePlanGetShaper(plan)

    override fun setCreate(): Long = Jni.setCreate()
    override fun setReference(set: Long): Long = Jni.setReference(set)
    override fun setDestroy(set: Long) = Jni.setDestroy(set)
    override fun setClear(set: Long) = Jni.setClear(set)
    override fun setInvert(set: Long) = Jni.setInvert(set)
    override fun setInverted(set: Long): Boolean = Jni.setInverted(set)
    override fun setAdd(set: Long, codepoint: Int) = Jni.setAdd(set, codepoint)
    override fun setAddRange(set: Long, first: Int, last: Int) = Jni.setAddRange(set, first, last)
    override fun setAddSortedArray(set: Long, values: IntArray) = Jni.setAddSortedArray(set, values)
    override fun setHas(set: Long, codepoint: Int): Boolean = Jni.setHas(set, codepoint)
    override fun setDel(set: Long, codepoint: Int) = Jni.setDel(set, codepoint)
    override fun setDelRange(set: Long, first: Int, last: Int) = Jni.setDelRange(set, first, last)
    override fun setPopulation(set: Long): Int = Jni.setPopulation(set)
    override fun setMin(set: Long): Int = Jni.setMin(set)
    override fun setMax(set: Long): Int = Jni.setMax(set)
    override fun setIsEmpty(set: Long): Boolean = Jni.setIsEmpty(set)
    override fun setNext(set: Long, codepoint: Int): Int = Jni.setNext(set, codepoint)
    override fun setUnion(set: Long, other: Long) = Jni.setUnion(set, other)
    override fun setIntersect(set: Long, other: Long) = Jni.setIntersect(set, other)
    override fun setSubtract(set: Long, other: Long) = Jni.setSubtract(set, other)
    override fun setIterate(set: Long): IntArray = Jni.setIterate(set)
    override fun setEquals(set: Long, other: Long): Boolean = Jni.setEquals(set, other)

    override fun mapCreate(): Long = Jni.mapCreate()
    override fun mapReference(map: Long): Long = Jni.mapReference(map)
    override fun mapDestroy(map: Long) = Jni.mapDestroy(map)
    override fun mapClear(map: Long) = Jni.mapClear(map)
    override fun mapSet(map: Long, key: Int, value: Int) = Jni.mapSet(map, key, value)
    override fun mapGet(map: Long, key: Int): Int = Jni.mapGet(map, key)
    override fun mapHas(map: Long, key: Int): Boolean = Jni.mapHas(map, key)
    override fun mapDel(map: Long, key: Int) = Jni.mapDel(map, key)
    override fun mapPopulation(map: Long): Int = Jni.mapPopulation(map)
    override fun mapIsEmpty(map: Long): Boolean = Jni.mapIsEmpty(map)
    override fun mapEquals(map: Long, other: Long): Boolean = Jni.mapEquals(map, other)
    override fun mapEntries(map: Long): IntArray = Jni.mapEntries(map)

    override fun unicodeScript(codepoint: Int): Int = Jni.unicodeScript(codepoint)
    override fun unicodeGeneralCategory(codepoint: Int): Int = Jni.unicodeGeneralCategory(codepoint)
    override fun unicodeCombiningClass(codepoint: Int): Int = Jni.unicodeCombiningClass(codepoint)
    override fun unicodeMirroring(codepoint: Int): Int = Jni.unicodeMirroring(codepoint)
    override fun unicodeCompose(a: Int, b: Int): Int? = Jni.unicodeCompose(a, b).takeIf { it >= 0 }
    override fun unicodeDecompose(ab: Int): IntArray? = Jni.unicodeDecompose(ab)

    override fun call(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): Long =
        Jni.call(op, a0, a1, a2, a3, a4)

    override fun callBuffer(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long, capacity: Int): ByteArray =
        Jni.callBuffer(op, a0, a1, a2, a3, a4, capacity)

    override fun callString(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): String? =
        Jni.callString(op, a0, a1, a2, a3, a4)
}

internal actual fun createHbBackend(): HbBackend = JvmBackend
