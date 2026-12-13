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

/** Four-byte OpenType tags. */
object HbTag {
    const val NONE: Int = 0

    /** Builds a tag from a four-character string. */
    fun fromString(value: String): Int = HarfBuzz.backend.tagFromString(value)

    /** Formats [tag] as its four-character representation. */
    fun toString(tag: Int): String = HarfBuzz.backend.tagToString(tag)
}

enum class HbDirection(val value: Int) {
    INVALID(0),
    LTR(4),
    RTL(5),
    TTB(6),
    BTT(7),
    ;

    val isHorizontal: Boolean get() = this == LTR || this == RTL
    val isVertical: Boolean get() = this == TTB || this == BTT
    val isBackward: Boolean get() = this == RTL || this == BTT
    val isForward: Boolean get() = this == LTR || this == TTB

    companion object {
        fun fromValue(value: Int): HbDirection = entries.firstOrNull { it.value == value } ?: INVALID
    }
}

enum class HbClusterLevel(val value: Int) {
    MONOTONE_GRAPHEMES(0),
    MONOTONE_CHARACTERS(1),
    CHARACTERS(2),
    GRAPHEMES(3),
    ;

    companion object {
        fun fromValue(value: Int): HbClusterLevel =
            entries.firstOrNull { it.value == value } ?: MONOTONE_GRAPHEMES
    }
}

enum class HbContentType(val value: Int) {
    INVALID(0),
    UNICODE(1),
    GLYPHS(2),
    ;

    companion object {
        fun fromValue(value: Int): HbContentType = entries.firstOrNull { it.value == value } ?: INVALID
    }
}

/** Flags accepted by [HbBuffer.flags] and [HbBuffer.serialize]. */
object HbBufferFlags {
    const val DEFAULT: Int = 0x00000000
    const val BOT: Int = 0x00000001
    const val EOT: Int = 0x00000002
    const val PRESERVE_DEFAULT_IGNORABLES: Int = 0x00000004
    const val REMOVE_DEFAULT_IGNORABLES: Int = 0x00000008
    const val DO_NOT_INSERT_DOTTED_CIRCLE: Int = 0x00000010
    const val VERIFY: Int = 0x00000020
    const val PRODUCE_UNSAFE_TO_CONCAT: Int = 0x00000040
    const val PRODUCE_SAFE_TO_INSERT_TATWEEL: Int = 0x00000080
    const val DEFINED: Int = 0x000000FF
}

/** Flags returned in [HbGlyphInfo.flags]. */
object HbGlyphFlags {
    const val UNSAFE_TO_BREAK: Int = 0x00000001
    const val UNSAFE_TO_CONCAT: Int = 0x00000002
    const val SAFE_TO_INSERT_TATWEEL: Int = 0x00000004
    const val DEFINED: Int = 0x0000000F
}

/** Flags accepted by [HbBuffer.serialize]. */
object HbSerializeFlags {
    const val DEFAULT: Int = 0x00000000
    const val NO_CLUSTERS: Int = 0x00000001
    const val NO_POSITIONS: Int = 0x00000002
    const val NO_GLYPH_NAMES: Int = 0x00000004
    const val GLYPH_EXTENTS: Int = 0x00000008
    const val GLYPH_FLAGS: Int = 0x00000010
    const val NO_ADVANCES: Int = 0x00000020
}

/** An OpenType feature setting. */
data class HbFeature(
    val tag: Int,
    val value: UInt = 1u,
    val start: UInt = 0u,
    val end: UInt = UInt.MAX_VALUE,
) {
    val tagString: String get() = HbTag.toString(tag)

    override fun toString(): String =
        HarfBuzz.backend.featureToString(tag, value.toInt(), start.toInt(), end.toInt())

    companion object {
        fun fromString(value: String): HbFeature {
            val packed = HarfBuzz.backend.featureFromString(value)
                ?: throw IllegalArgumentException("Invalid HarfBuzz feature: $value")
            return HbFeature(packed[0], packed[1].toUInt(), packed[2].toUInt(), packed[3].toUInt())
        }

        /** Convenience constructor for `liga`, `kern`, ... */
        fun of(tag: String, value: UInt = 1u, start: UInt = 0u, end: UInt = UInt.MAX_VALUE): HbFeature =
            HbFeature(HbTag.fromString(tag), value, start, end)
    }
}

/** A variable-font axis setting. */
data class HbVariation(val tag: Int, val value: Float) {
    val tagString: String get() = HbTag.toString(tag)

    override fun toString(): String = HarfBuzz.backend.variationToString(tag, value)

    companion object {
        fun fromString(value: String): HbVariation {
            val parsed = HarfBuzz.backend.variationFromString(value)
                ?: throw IllegalArgumentException("Invalid HarfBuzz variation: $value")
            return HbVariation(parsed.tag, parsed.value)
        }
    }
}

data class HbGlyphInfo(
    /** Glyph ID after shaping (HarfBuzz names the field `codepoint`). */
    val codepoint: Int,
    val cluster: Int,
    val mask: Int,
    val flags: Int,
    internal val var1: Int = 0,
    internal val var2: Int = 0,
) {
    val glyphId: Int get() = codepoint
    val isUnsafeToBreak: Boolean get() = flags and HbGlyphFlags.UNSAFE_TO_BREAK != 0
    val isUnsafeToConcat: Boolean get() = flags and HbGlyphFlags.UNSAFE_TO_CONCAT != 0
    val isSafeToInsertTatweel: Boolean get() = flags and HbGlyphFlags.SAFE_TO_INSERT_TATWEEL != 0
}

data class HbGlyphPosition(
    val xAdvance: Int,
    val yAdvance: Int,
    val xOffset: Int,
    val yOffset: Int,
    internal val varValue: Int = 0,
)

data class HbFontExtents(val ascender: Int, val descender: Int, val lineGap: Int)

data class HbGlyphExtents(val xBearing: Int, val yBearing: Int, val width: Int, val height: Int)

data class HbPoint(val x: Int, val y: Int)

/** Direction/script/language triple stored on an [HbBuffer]. */
data class HbSegmentProperties(
    val direction: HbDirection,
    val script: Int,
    val language: String?,
)

/** Selected OpenType feature list helpers. */
object HbFeatures {
    fun ligatures(enabled: Boolean = true): List<HbFeature> =
        listOf(HbFeature.of("liga", if (enabled) 1u else 0u))

    fun kerning(enabled: Boolean = true): List<HbFeature> =
        listOf(HbFeature.of("kern", if (enabled) 1u else 0u))

    fun variableCff2(): List<HbFeature> = listOf(HbFeature.of("varc"))
}
