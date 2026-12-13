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

import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Entry point for the HarfBuzz binding.
 *
 * Every native object is reference-counted by HarfBuzz and exposed as an
 * [AutoCloseable] Kotlin wrapper. [close] is deterministic: the wrapper drops
 * its reference immediately and rejects further use, so `use {}` (or explicit
 * `close()`) is enough; no GC/finalizer is involved.
 */
object HarfBuzz {
    internal val backend: HbBackend by lazy { createHbBackend() }

    /** The underlying HarfBuzz library version, e.g. `15.2.0`. */
    val versionString: String get() = backend.versionString

    fun versionAtLeast(major: Int, minor: Int, micro: Int): Boolean =
        backend.versionAtLeast(major, minor, micro)

    /** Shapes [buffer] with [font] in place. */
    fun shape(font: HbFont, buffer: HbBuffer, features: List<HbFeature> = emptyList()) {
        backend.shape((font as HbObject).handle, (buffer as HbObject).handle, packFeatures(features))
    }

    /** Shapes [buffer], requiring one of [shapers]; returns false if none succeeded. */
    fun shapeFull(
        font: HbFont,
        buffer: HbBuffer,
        features: List<HbFeature> = emptyList(),
        shapers: List<String>? = null,
    ): Boolean = backend.shapeFull(
        (font as HbObject).handle,
        (buffer as HbObject).handle,
        packFeatures(features),
        shapers?.toTypedArray() ?: emptyArray(),
    )

    /** Shapers compiled into the underlying library, in fallback order. */
    val shapers: List<String> get() = backend.shapeListShapers().toList()

    fun scriptFromString(value: String): Int = backend.scriptFromString(value)
    fun scriptToString(script: Int): String = backend.scriptToString(script)
    fun scriptHorizontalDirection(script: Int): HbDirection =
        HbDirection.fromValue(backend.scriptHorizontalDirection(script))

    fun languageFromString(value: String): String =
        backend.languageToString(backend.languageFromString(value))

    fun tagFromString(value: String): Int = backend.tagFromString(value)
    fun tagToString(tag: Int): String = backend.tagToString(tag)
}

/** Common deterministic handle wrapper. */
@OptIn(ExperimentalAtomicApi::class)
internal abstract class HbObject(
    protected val backend: HbBackend,
    handle: Long,
) : AutoCloseable {
    private val handleRef = AtomicLong(handle)

    @Volatile
    private var closed = false

    val handle: Long
        get() {
            val current = handleRef.load()
            check(current != 0L) { "${this::class.simpleName} is closed" }
            return current
        }

    val isClosed: Boolean get() = handleRef.load() == 0L

    protected abstract fun destroyHandle(backend: HbBackend, handle: Long)

    override fun close() {
        if (closed) return
        closed = true
        val current = handleRef.exchange(0L)
        if (current != 0L) destroyHandle(backend, current)
    }
}

/** A HarfBuzz blob (immutable byte buffer). */
interface HbBlob : AutoCloseable {
    val length: Int
    fun toByteArray(): ByteArray
    fun subBlob(offset: Int, length: Int): HbBlob
    fun reference(): HbBlob

    companion object {
        fun fromBytes(bytes: ByteArray): HbBlob = HbBlobImpl(HarfBuzz.backend, HarfBuzz.backend.blobCreate(bytes))

        /** Loads a font file. Unsupported on wasmJs; read the bytes and use [fromBytes] there. */
        fun fromFile(path: String): HbBlob {
            val backend = HarfBuzz.backend
            val handle = backend.blobCreateFromFile(path)
            if (handle == 0L) {
                throw IllegalArgumentException("Unable to read HarfBuzz blob from $path")
            }
            if (backend.blobLength(handle) <= 0) {
                backend.blobDestroy(handle)
                throw IllegalArgumentException("Unable to read HarfBuzz blob from $path (empty file)")
            }
            return HbBlobImpl(backend, handle)
        }
    }
}

internal class HbBlobImpl(backend: HbBackend, handle: Long) : HbObject(backend, handle), HbBlob {
    override val length: Int get() = backend.blobLength(handle)

    override fun toByteArray(): ByteArray = backend.blobData(handle)

    override fun subBlob(offset: Int, length: Int): HbBlob =
        HbBlobImpl(backend, backend.blobSubBlob(handle, offset, length))

    override fun reference(): HbBlob = HbBlobImpl(backend, backend.blobReference(handle))

    override fun destroyHandle(backend: HbBackend, handle: Long) = backend.blobDestroy(handle)
}

/** A HarfBuzz face (font file plus face index). */
interface HbFace : AutoCloseable {
    val upem: Int
    val glyphCount: Int
    val index: Int
    val tableTags: IntArray

    /** Returns a copy of the raw table bytes, or null when the table is absent/empty. */
    fun tableBytes(tag: Int): ByteArray?
    fun tableBytes(tag: String): ByteArray? = tableBytes(HbTag.fromString(tag))
    fun hasTable(tag: Int): Boolean = tableTags.any { it == tag }
    fun hasTable(tag: String): Boolean = hasTable(HbTag.fromString(tag))
    fun referenceBlob(): HbBlob
    fun reference(): HbFace

    companion object {
        fun create(blob: HbBlob, index: Int = 0): HbFace {
            val impl = blob as HbObject
            return HbFaceImpl(HarfBuzz.backend, HarfBuzz.backend.faceCreate(impl.handle, index), blob)
        }

        fun fromFile(path: String, index: Int = 0): HbFace {
            val backend = HarfBuzz.backend
            val handle = backend.faceCreateFromFile(path, index)
            if (handle == 0L) {
                throw IllegalArgumentException("Unable to load HarfBuzz face from $path (index $index)")
            }
            if (backend.faceUpem(handle) <= 0) {
                backend.faceDestroy(handle)
                throw IllegalArgumentException("Unable to load HarfBuzz face from $path (index $index)")
            }
            return HbFaceImpl(backend, handle, null)
        }
    }
}

internal class HbFaceImpl(
    backend: HbBackend,
    handle: Long,
    private val sourceBlob: HbBlob?,
) : HbObject(backend, handle), HbFace {
    override val upem: Int get() = backend.faceUpem(handle)
    override val glyphCount: Int get() = backend.faceGlyphCount(handle)
    override val index: Int get() = backend.faceIndex(handle)
    override val tableTags: IntArray get() = backend.faceTableTags(handle)

    override fun tableBytes(tag: Int): ByteArray? = backend.faceTableData(handle, tag)

    override fun referenceBlob(): HbBlob = HbBlobImpl(backend, backend.faceReferenceBlob(handle))

    override fun reference(): HbFace = HbFaceImpl(backend, backend.faceReference(handle), sourceBlob)

    override fun destroyHandle(backend: HbBackend, handle: Long) = backend.faceDestroy(handle)
}

/** A HarfBuzz font: a face plus scale, ppem, variations and optional parent. */
interface HbFont : AutoCloseable {
    val face: HbFace
    val parent: HbFont?
    var scaleX: Int
    var scaleY: Int
    var ppemX: Int
    var ppemY: Int
    val extents: HbFontExtents

    fun setScale(xScale: Int, yScale: Int)
    fun setPpem(xPpem: Int, yPpem: Int)
    fun setVariations(variations: List<HbVariation>)

    /** Sets one axis without resetting the others. */
    fun setVariation(tag: Int, value: Float)

    /** Returns the glyph ID or null when the character has no glyph. */
    fun glyph(unicode: Int, variationSelector: Int = 0): Int?
    fun nominalGlyph(unicode: Int): Int?
    fun variationGlyph(unicode: Int, variationSelector: Int): Int?
    fun glyphName(glyph: Int, maxLength: Int = 64): String?
    fun glyphFromName(name: String): Int?
    fun glyphHAdvance(glyph: Int): Int
    fun glyphVAdvance(glyph: Int): Int
    fun glyphExtents(glyph: Int): HbGlyphExtents?
    fun glyphContourPoint(glyph: Int, pointIndex: Int): HbPoint?
    fun glyphHOrigin(glyph: Int): HbPoint?
    fun setSyntheticBold(x: Float, y: Float = 0f, inPlace: Boolean = false)
    fun setSyntheticSlant(slant: Float)
    fun setParent(parent: HbFont?)
    fun subFont(): HbFont
    fun reference(): HbFont

    companion object {
        fun create(face: HbFace): HbFont {
            val impl = face as HbObject
            return HbFontImpl(HarfBuzz.backend, HarfBuzz.backend.fontCreate(impl.handle), face, null)
        }

        fun createSubFont(parent: HbFont): HbFont =
            HbFontImpl(HarfBuzz.backend, HarfBuzz.backend.fontCreateSubFont((parent as HbObject).handle), parent.face, parent)
    }
}

internal class HbFontImpl(
    backend: HbBackend,
    handle: Long,
    override val face: HbFace,
    private val sourceParent: HbFont?,
) : HbObject(backend, handle), HbFont {
    override val parent: HbFont?
        get() {
            val p = backend.fontGetParent(handle)
            return if (p == 0L) null else HbFontImpl(backend, p, face, null)
        }

    override var scaleX: Int
        get() = backend.fontScaleX(handle)
        set(value) = backend.fontSetScale(handle, value, scaleY)

    override var scaleY: Int
        get() = backend.fontScaleY(handle)
        set(value) = backend.fontSetScale(handle, scaleX, value)

    override var ppemX: Int
        get() = backend.fontPpemX(handle)
        set(value) = backend.fontSetPpem(handle, value, ppemY)

    override var ppemY: Int
        get() = backend.fontPpemY(handle)
        set(value) = backend.fontSetPpem(handle, ppemX, value)

    override val extents: HbFontExtents
        get() {
            val values = backend.fontGetExtents(handle) ?: return HbFontExtents(0, 0, 0)
            return HbFontExtents(values[0], values[1], values[2])
        }

    override fun setScale(xScale: Int, yScale: Int) = backend.fontSetScale(handle, xScale, yScale)

    override fun setPpem(xPpem: Int, yPpem: Int) = backend.fontSetPpem(handle, xPpem, yPpem)

    override fun setVariations(variations: List<HbVariation>) =
        backend.fontSetVariations(handle, packVariations(variations))

    override fun setVariation(tag: Int, value: Float) = backend.fontSetVariation(handle, tag, value)

    override fun glyph(unicode: Int, variationSelector: Int): Int? =
        backend.fontGetGlyph(handle, unicode, variationSelector).takeIf { it >= 0 }

    override fun nominalGlyph(unicode: Int): Int? =
        backend.fontGetNominalGlyph(handle, unicode).takeIf { it >= 0 }

    override fun variationGlyph(unicode: Int, variationSelector: Int): Int? =
        backend.fontGetVariationGlyph(handle, unicode, variationSelector).takeIf { it >= 0 }

    override fun glyphName(glyph: Int, maxLength: Int): String? =
        backend.fontGetGlyphName(handle, glyph, maxLength)

    override fun glyphFromName(name: String): Int? =
        backend.fontGetGlyphFromName(handle, name).takeIf { it >= 0 }

    override fun glyphHAdvance(glyph: Int): Int = backend.fontGetGlyphHAdvance(handle, glyph)

    override fun glyphVAdvance(glyph: Int): Int = backend.fontGetGlyphVAdvance(handle, glyph)

    override fun glyphExtents(glyph: Int): HbGlyphExtents? {
        val values = backend.fontGetGlyphExtents(handle, glyph) ?: return null
        return HbGlyphExtents(values[0], values[1], values[2], values[3])
    }

    override fun glyphContourPoint(glyph: Int, pointIndex: Int): HbPoint? {
        val values = backend.fontGetGlyphContourPoint(handle, glyph, pointIndex) ?: return null
        return HbPoint(values[0], values[1])
    }

    override fun glyphHOrigin(glyph: Int): HbPoint? {
        val values = backend.fontGetGlyphHOrigin(handle, glyph) ?: return null
        return HbPoint(values[0], values[1])
    }

    override fun setSyntheticBold(x: Float, y: Float, inPlace: Boolean) =
        backend.fontSetSyntheticBold(handle, x, y, inPlace)

    override fun setSyntheticSlant(slant: Float) = backend.fontSetSyntheticSlant(handle, slant)

    override fun setParent(parent: HbFont?) =
        backend.fontSetParent(handle, (parent as HbObject?)?.handle ?: 0L)

    override fun subFont(): HbFont = HbFont.createSubFont(this)

    override fun reference(): HbFont = HbFontImpl(backend, backend.fontReference(handle), face, sourceParent)

    override fun destroyHandle(backend: HbBackend, handle: Long) = backend.fontDestroy(handle)
}

/** A HarfBuzz shaping buffer. */
interface HbBuffer : AutoCloseable {
    var direction: HbDirection
    var script: Int
    var language: String?
    var clusterLevel: HbClusterLevel
    var flags: Int
    var contentType: HbContentType
    var replacementCodepoint: Int
    val glyphCount: Int
    val hasPositions: Boolean
    val segmentProperties: HbSegmentProperties
        get() = HbSegmentProperties(direction, script, language)

    fun setScript(script: String) {
        this.script = HarfBuzz.scriptFromString(script)
    }


    fun addText(text: String, itemOffset: Int = 0, itemLength: Int = -1) {
        val bytes = text.encodeToByteArray()
        val length = if (itemLength < 0) bytes.size - itemOffset else itemLength
        require(itemOffset >= 0 && length >= 0 && itemOffset + length <= bytes.size) {
            "Invalid UTF-8 item range [$itemOffset, ${itemOffset + length}) for ${bytes.size} bytes"
        }
        addUtf8(bytes, itemOffset, length)
    }

    fun addUtf8(bytes: ByteArray, itemOffset: Int = 0, itemLength: Int = -1)
    fun addUtf16(text: String, itemOffset: Int = 0, itemLength: Int = -1)
    fun addUtf32(codepoints: IntArray, itemOffset: Int = 0, itemLength: Int = -1)
    fun addCodepoints(codepoints: IntArray, itemOffset: Int = 0, itemLength: Int = -1)
    fun guessSegmentProperties()
    fun reset()
    fun clearContents()
    fun preAllocate(size: Int): Boolean
    fun glyphInfos(): List<HbGlyphInfo>
    fun glyphPositions(): List<HbGlyphPosition>
    fun serialize(
        font: HbFont? = null,
        start: Int = 0,
        end: Int = -1,
        flags: Int = HbSerializeFlags.DEFAULT,
    ): String?
    fun reference(): HbBuffer

    companion object {
        fun create(): HbBuffer = HbBufferImpl(HarfBuzz.backend, HarfBuzz.backend.bufferCreate())
    }
}

internal class HbBufferImpl(backend: HbBackend, handle: Long) : HbObject(backend, handle), HbBuffer {
    override var direction: HbDirection
        get() = HbDirection.fromValue(backend.bufferGetDirection(handle))
        set(value) = backend.bufferSetDirection(handle, value.value)

    override var script: Int
        get() = backend.bufferGetScript(handle)
        set(value) = backend.bufferSetScript(handle, value)

    override var language: String?
        get() = backend.bufferGetLanguage(handle)
        set(value) = backend.bufferSetLanguage(handle, value ?: "")

    override var clusterLevel: HbClusterLevel
        get() = HbClusterLevel.fromValue(backend.bufferGetClusterLevel(handle))
        set(value) = backend.bufferSetClusterLevel(handle, value.value)

    override var flags: Int
        get() = backend.bufferGetFlags(handle)
        set(value) = backend.bufferSetFlags(handle, value)

    override var contentType: HbContentType
        get() = HbContentType.fromValue(backend.bufferGetContentType(handle))
        set(value) = backend.bufferSetContentType(handle, value.value)

    override var replacementCodepoint: Int
        get() = backend.bufferGetReplacementCodepoint(handle)
        set(value) = backend.bufferSetReplacementCodepoint(handle, value)

    override val glyphCount: Int get() = backend.bufferLength(handle)
    override val hasPositions: Boolean get() = backend.bufferHasPositions(handle)

    override fun addUtf8(bytes: ByteArray, itemOffset: Int, itemLength: Int) {
        val length = if (itemLength < 0) bytes.size - itemOffset else itemLength
        require(itemOffset >= 0 && length >= 0 && itemOffset + length <= bytes.size)
        backend.bufferAddUtf8(handle, bytes, itemOffset, length)
    }

    override fun addUtf16(text: String, itemOffset: Int, itemLength: Int) {
        val units = ShortArray(text.length) { text[it].code.toShort() }
        val length = if (itemLength < 0) units.size - itemOffset else itemLength
        require(itemOffset >= 0 && length >= 0 && itemOffset + length <= units.size)
        backend.bufferAddUtf16(handle, units, itemOffset, length)
    }

    override fun addUtf32(codepoints: IntArray, itemOffset: Int, itemLength: Int) {
        val length = if (itemLength < 0) codepoints.size - itemOffset else itemLength
        require(itemOffset >= 0 && length >= 0 && itemOffset + length <= codepoints.size)
        backend.bufferAddUtf32(handle, codepoints, itemOffset, length)
    }

    override fun addCodepoints(codepoints: IntArray, itemOffset: Int, itemLength: Int) {
        val length = if (itemLength < 0) codepoints.size - itemOffset else itemLength
        require(itemOffset >= 0 && length >= 0 && itemOffset + length <= codepoints.size)
        backend.bufferAddCodepoints(handle, codepoints, itemOffset, length)
    }

    override fun guessSegmentProperties() = backend.bufferGuessSegmentProperties(handle)

    override fun reset() = backend.bufferReset(handle)

    override fun clearContents() = backend.bufferClearContents(handle)

    override fun preAllocate(size: Int): Boolean = backend.bufferPreAllocate(handle, size)

    override fun glyphInfos(): List<HbGlyphInfo> {
        val values = backend.bufferGlyphInfos(handle)
        return List(values.size / 6) { index ->
            val offset = index * 6
            HbGlyphInfo(
                codepoint = values[offset],
                cluster = values[offset + 1],
                mask = values[offset + 2],
                flags = values[offset + 3],
                var1 = values[offset + 4],
                var2 = values[offset + 5],
            )
        }
    }

    override fun glyphPositions(): List<HbGlyphPosition> {
        val values = backend.bufferGlyphPositions(handle)
        return List(values.size / 5) { index ->
            val offset = index * 5
            HbGlyphPosition(
                xAdvance = values[offset],
                yAdvance = values[offset + 1],
                xOffset = values[offset + 2],
                yOffset = values[offset + 3],
                varValue = values[offset + 4],
            )
        }
    }

    override fun serialize(font: HbFont?, start: Int, end: Int, flags: Int): String? {
        val last = if (end < 0) glyphCount else end
        return backend.bufferSerializeGlyphs(handle, (font as HbObject?)?.handle ?: 0L, start, last, flags)
    }

    override fun reference(): HbBuffer = HbBufferImpl(backend, backend.bufferReference(handle))

    override fun destroyHandle(backend: HbBackend, handle: Long) = backend.bufferDestroy(handle)
}

/** A reusable shape plan. */
interface HbShapePlan : AutoCloseable {
    val shaper: String?
    fun execute(font: HbFont, buffer: HbBuffer, features: List<HbFeature> = emptyList()): Boolean
    fun reference(): HbShapePlan

    companion object {
        fun create(
            face: HbFace,
            direction: HbDirection,
            script: Int,
            language: String? = null,
            features: List<HbFeature> = emptyList(),
            shapers: List<String> = emptyList(),
            cached: Boolean = false,
        ): HbShapePlan {
            val handle = HarfBuzz.backend.shapePlanCreate(
                (face as HbObject).handle,
                direction.value,
                script,
                language,
                packFeatures(features),
                shapers.toTypedArray(),
                cached,
            )
            return HbShapePlanImpl(HarfBuzz.backend, handle)
        }
    }
}

internal class HbShapePlanImpl(backend: HbBackend, handle: Long) : HbObject(backend, handle), HbShapePlan {
    override val shaper: String? get() = backend.shapePlanGetShaper(handle)

    override fun execute(font: HbFont, buffer: HbBuffer, features: List<HbFeature>): Boolean =
        backend.shapePlanExecute(handle, (font as HbObject).handle, (buffer as HbObject).handle, packFeatures(features))

    override fun reference(): HbShapePlan = HbShapePlanImpl(backend, backend.shapePlanReference(handle))

    override fun destroyHandle(backend: HbBackend, handle: Long) = backend.shapePlanDestroy(handle)
}

/** A HarfBuzz set of Unicode codepoints (or glyph IDs). */
interface HbSet : AutoCloseable {
    val size: Int
    val isEmpty: Boolean
    val isInverted: Boolean
    val min: Int
    val max: Int

    /** Smallest value, or null when the set is empty. */
    val minUInt: UInt? get() = if (isEmpty) null else min.toUInt()

    /** Largest value, or null when the set is empty. */
    val maxUInt: UInt? get() = if (isEmpty) null else max.toUInt()

    fun add(codepoint: Int)
    fun addRange(first: Int, last: Int)
    fun addAll(vararg codepoints: Int)
    fun addSorted(values: IntArray)
    fun addSortedUnsigned(values: UIntArray) {
        addSorted(IntArray(values.size) { values[it].toInt() })
    }
    operator fun contains(codepoint: Int): Boolean
    fun remove(codepoint: Int)
    fun removeRange(first: Int, last: Int)
    fun clear()
    fun invert()
    fun next(codepoint: Int): Int?
    fun union(other: HbSet)
    fun intersect(other: HbSet)
    fun subtract(other: HbSet)
    fun toIntArray(): IntArray

    // Unsigned variants for the full uint32 hb_codepoint_t range.
    fun addUnsigned(codepoint: UInt) = add(codepoint.toInt())
    fun addRangeUnsigned(first: UInt, last: UInt) = addRange(first.toInt(), last.toInt())
    fun containsUnsigned(codepoint: UInt): Boolean = contains(codepoint.toInt())
    fun removeUnsigned(codepoint: UInt) = remove(codepoint.toInt())
    fun removeRangeUnsigned(first: UInt, last: UInt) = removeRange(first.toInt(), last.toInt())

    /** Next value greater than [codepoint], or null when none remains. */
    fun nextUInt(codepoint: UInt): UInt?

    fun toUIntArray(): UIntArray {
        val values = toIntArray()
        return UIntArray(values.size) { values[it].toUInt() }
    }

    fun reference(): HbSet

    companion object {
        fun create(): HbSet = HbSetImpl(HarfBuzz.backend, HarfBuzz.backend.setCreate())
        fun of(vararg codepoints: Int): HbSet = create().apply { addAll(*codepoints) }
        fun ofRange(first: Int, last: Int): HbSet = create().apply { addRange(first, last) }
        fun ofUnsigned(vararg codepoints: UInt): HbSet = create().apply {
            codepoints.forEach { addUnsigned(it) }
        }
        fun ofRangeUnsigned(first: UInt, last: UInt): HbSet = create().apply {
            addRangeUnsigned(first, last)
        }
    }
}

internal class HbSetImpl(backend: HbBackend, handle: Long) : HbObject(backend, handle), HbSet {
    override val size: Int get() = backend.setPopulation(handle)
    override val isEmpty: Boolean get() = backend.setIsEmpty(handle)
    override val isInverted: Boolean get() = backend.setInverted(handle)
    override val min: Int get() = backend.setMin(handle)
    override val max: Int get() = backend.setMax(handle)

    override fun add(codepoint: Int) = backend.setAdd(handle, codepoint)
    override fun addRange(first: Int, last: Int) = backend.setAddRange(handle, first, last)
    override fun addAll(vararg codepoints: Int) = codepoints.forEach { backend.setAdd(handle, it) }
    override fun addSorted(values: IntArray) = backend.setAddSortedArray(handle, values)
    override fun contains(codepoint: Int): Boolean = backend.setHas(handle, codepoint)
    override fun remove(codepoint: Int) = backend.setDel(handle, codepoint)
    override fun removeRange(first: Int, last: Int) = backend.setDelRange(handle, first, last)
    override fun clear() = backend.setClear(handle)
    override fun invert() = backend.setInvert(handle)
    override fun next(codepoint: Int): Int? = backend.setNext(handle, codepoint).takeIf { it >= 0 }
    override fun nextUInt(codepoint: UInt): UInt? {
        val next = backend.setNext(handle, codepoint.toInt())
        return if (next == -1) null else next.toUInt()
    }
    override fun union(other: HbSet) = backend.setUnion(handle, (other as HbObject).handle)
    override fun intersect(other: HbSet) = backend.setIntersect(handle, (other as HbObject).handle)
    override fun subtract(other: HbSet) = backend.setSubtract(handle, (other as HbObject).handle)
    override fun toIntArray(): IntArray = backend.setIterate(handle)
    override fun reference(): HbSet = HbSetImpl(backend, backend.setReference(handle))

    override fun destroyHandle(backend: HbBackend, handle: Long) = backend.setDestroy(handle)
}

/** A HarfBuzz map from codepoints to codepoints. */
interface HbMap : AutoCloseable {
    val size: Int
    val isEmpty: Boolean

    operator fun get(key: Int): Int
    operator fun set(key: Int, value: Int)
    fun containsKey(key: Int): Boolean
    fun remove(key: Int)
    fun clear()
    fun keys(): IntArray
    fun entries(): Map<Int, Int>

    // Unsigned variants for the full uint32 hb_codepoint_t range.
    fun getUnsigned(key: UInt): UInt = get(key.toInt()).toUInt()
    fun setUnsigned(key: UInt, value: UInt) = set(key.toInt(), value.toInt())
    fun containsKeyUnsigned(key: UInt): Boolean = containsKey(key.toInt())
    fun removeUnsigned(key: UInt) = remove(key.toInt())
    fun keysUnsigned(): UIntArray {
        val values = keys()
        return UIntArray(values.size) { values[it].toUInt() }
    }
    fun entriesUnsigned(): Map<UInt, UInt> = entries().entries.associate {
        it.key.toUInt() to it.value.toUInt()
    }

    fun reference(): HbMap

    companion object {
        fun create(): HbMap = HbMapImpl(HarfBuzz.backend, HarfBuzz.backend.mapCreate())
    }
}

internal class HbMapImpl(backend: HbBackend, handle: Long) : HbObject(backend, handle), HbMap {
    override val size: Int get() = backend.mapPopulation(handle)
    override val isEmpty: Boolean get() = backend.mapIsEmpty(handle)

    override fun get(key: Int): Int = backend.mapGet(handle, key)
    override fun set(key: Int, value: Int) = backend.mapSet(handle, key, value)
    override fun containsKey(key: Int): Boolean = backend.mapHas(handle, key)
    override fun remove(key: Int) = backend.mapDel(handle, key)
    override fun clear() = backend.mapClear(handle)
    override fun keys(): IntArray {
        val values = backend.mapEntries(handle)
        return IntArray(values.size / 2) { values[it * 2] }
    }
    override fun entries(): Map<Int, Int> {
        val values = backend.mapEntries(handle)
        return buildMap(values.size / 2) {
            for (index in 0 until values.size / 2) put(values[index * 2], values[index * 2 + 1])
        }
    }

    override fun reference(): HbMap = HbMapImpl(backend, backend.mapReference(handle))

    override fun destroyHandle(backend: HbBackend, handle: Long) = backend.mapDestroy(handle)
}

/** Default Unicode character database queries. */
object HbUnicode {
    fun script(codepoint: Int): Int = HarfBuzz.backend.unicodeScript(codepoint)
    fun generalCategory(codepoint: Int): Int = HarfBuzz.backend.unicodeGeneralCategory(codepoint)
    fun combiningClass(codepoint: Int): Int = HarfBuzz.backend.unicodeCombiningClass(codepoint)
    fun mirroring(codepoint: Int): Int = HarfBuzz.backend.unicodeMirroring(codepoint)
    fun compose(a: Int, b: Int): Int? = HarfBuzz.backend.unicodeCompose(a, b)
    fun decompose(ab: Int): IntArray? = HarfBuzz.backend.unicodeDecompose(ab)

    fun scriptTag(codepoint: Int): String = HarfBuzz.scriptToString(script(codepoint))
}
