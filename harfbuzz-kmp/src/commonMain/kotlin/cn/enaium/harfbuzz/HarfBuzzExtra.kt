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

import kotlin.jvm.JvmInline

/* ==================== decoding helpers ==================== */

private fun ByteArray.u32(offset: Int): Int =
    (this[offset].toInt() and 0xFF) or
        ((this[offset + 1].toInt() and 0xFF) shl 8) or
        ((this[offset + 2].toInt() and 0xFF) shl 16) or
        ((this[offset + 3].toInt() and 0xFF) shl 24)

private fun ByteArray.i32(offset: Int): Int = u32(offset)

private fun ByteArray.f32(offset: Int): Float = Float.fromBits(u32(offset))

private fun ByteArray.u64(offset: Int): Long =
    (u32(offset).toLong() and 0xFFFFFFFFL) or (u32(offset + 4).toLong() shl 32)

private fun ByteArray.u32s(): IntArray = IntArray(size / 4) { u32(it * 4) }
private fun ByteArray.f32s(): FloatArray = FloatArray(size / 4) { f32(it * 4) }

private fun hbHandle(value: Any): Long = (value as HbObject).handle

private fun hbCall(op: String, h0: Long, a0: Long = 0, a1: Long = 0, a2: Long = 0, a3: Long = 0): Long =
    HarfBuzz.backend.call(op, h0, a0, a1, a2, a3)

private fun hbCall0(op: String, a0: Long = 0, a1: Long = 0, a2: Long = 0, a3: Long = 0, a4: Long = 0): Long =
    HarfBuzz.backend.call(op, a0, a1, a2, a3, a4)

private fun hbCallBuffer(
    op: String,
    h0: Long,
    a0: Long = 0,
    a1: Long = 0,
    a2: Long = 0,
    a3: Long = 0,
): ByteArray = HarfBuzz.backend.callBuffer(op, h0, a0, a1, a2, a3)

private fun hbCallString(op: String, h0: Long, a0: Long = 0, a1: Long = 0): String? =
    HarfBuzz.backend.callString(op, h0, a0, a1)

private fun flags(value: Int, flag: Int): Boolean = value and flag != 0

/* ==================== common ==================== */

/** Packed HarfBuzz `hb_color_t`, laid out as `0xBBGGRRAA`. */
@JvmInline
value class HbColor(val value: UInt) {
    val alpha: Int get() = hbCall("common.color_alpha", value.toLong()).toInt()
    val red: Int get() = hbCall("common.color_red", value.toLong()).toInt()
    val green: Int get() = hbCall("common.color_green", value.toLong()).toInt()
    val blue: Int get() = hbCall("common.color_blue", value.toLong()).toInt()

    companion object {
        fun rgba(red: Int, green: Int, blue: Int, alpha: Int = 255): HbColor =
            HbColor(((alpha and 0xFF) or ((red and 0xFF) shl 8) or
                ((green and 0xFF) shl 16) or ((blue and 0xFF) shl 24)).toUInt())
    }
}

object HbOtMetricsTag {
    val HORIZONTAL_ASCENDER = HbTag.fromString("hasc")
    val HORIZONTAL_DESCENDER = HbTag.fromString("hdsc")
    val HORIZONTAL_LINE_GAP = HbTag.fromString("hlgp")
    val HORIZONTAL_CLIPPING_ASCENT = HbTag.fromString("hcla")
    val HORIZONTAL_CLIPPING_DESCENT = HbTag.fromString("hcld")
    val VERTICAL_ASCENDER = HbTag.fromString("vasc")
    val VERTICAL_DESCENDER = HbTag.fromString("vdsc")
    val VERTICAL_LINE_GAP = HbTag.fromString("vlgp")
    val HORIZONTAL_CARET_RISE = HbTag.fromString("hcrs")
    val HORIZONTAL_CARET_RUN = HbTag.fromString("hcrn")
    val HORIZONTAL_CARET_OFFSET = HbTag.fromString("hcof")
    val VERTICAL_CARET_RISE = HbTag.fromString("vcrs")
    val VERTICAL_CARET_RUN = HbTag.fromString("vcrn")
    val VERTICAL_CARET_OFFSET = HbTag.fromString("vcof")
    val X_HEIGHT = HbTag.fromString("xhgt")
    val CAP_HEIGHT = HbTag.fromString("cpht")
    val SUBSCRIPT_EM_X_SIZE = HbTag.fromString("sbxs")
    val SUBSCRIPT_EM_Y_SIZE = HbTag.fromString("sbys")
    val SUBSCRIPT_EM_X_OFFSET = HbTag.fromString("sbxo")
    val SUBSCRIPT_EM_Y_OFFSET = HbTag.fromString("sbyo")
    val SUPERSCRIPT_EM_X_SIZE = HbTag.fromString("spxs")
    val SUPERSCRIPT_EM_Y_SIZE = HbTag.fromString("spys")
    val SUPERSCRIPT_EM_X_OFFSET = HbTag.fromString("spxo")
    val SUPERSCRIPT_EM_Y_OFFSET = HbTag.fromString("spyo")
    val STRIKEOUT_SIZE = HbTag.fromString("strs")
    val STRIKEOUT_OFFSET = HbTag.fromString("stro")
    val UNDERLINE_SIZE = HbTag.fromString("unds")
    val UNDERLINE_OFFSET = HbTag.fromString("undo")
}

object HbStyleTag {
    val ITALIC = HbTag.fromString("ital")
    val OBLIQUE = HbTag.fromString("oblq")
    val WEIGHT = HbTag.fromString("wght")
    val WIDTH = HbTag.fromString("wdth")
    val OPTICAL_SIZE = HbTag.fromString("opsz")
    val SLANT = HbTag.fromString("slnt")
    val SLANT_RATIO = HbTag.fromString("Slnt")
}

/* ==================== name ==================== */

data class HbNameEntry(val nameId: Int, val language: String?)

object HbNameId {
    const val COPYRIGHT = 0
    const val FAMILY = 1
    const val SUBFAMILY = 2
    const val UNIQUE_ID = 3
    const val FULL_NAME = 4
    const val VERSION = 5
    const val POSTSCRIPT_NAME = 6
    const val TRADEMARK = 7
    const val MANUFACTURER = 8
    const val DESIGNER = 9
    const val DESCRIPTION = 10
    const val VENDOR_URL = 11
    const val DESIGNER_URL = 12
    const val LICENSE = 13
    const val LICENSE_URL = 14
    const val TYPOGRAPHIC_FAMILY = 16
    const val TYPOGRAPHIC_SUBFAMILY = 17
    const val COMPATIBLE_FULL = 18
    const val SAMPLE_TEXT = 19
    const val POSTSCRIPT_CID_FINDTFONT_NAME = 20
    const val WWS_FAMILY = 21
    const val WWS_SUBFAMILY = 22
    const val LIGHT_BACKGROUND_PALETTE = 23
    const val DARK_BACKGROUND_PALETTE = 24
    const val VARIATIONS_POSTSCRIPT_NAME_PREFIX = 25
}

fun HbFace.nameEntries(): List<HbNameEntry> {
    val data = hbCallBuffer("ot.name.entries", hbHandle(this))
    return List(data.size / 16) { index ->
        val offset = index * 16
        val languageHandle = data.u64(offset + 8)
        val language = if (languageHandle == 0L) null else HarfBuzz.backend.languageToString(languageHandle)
        HbNameEntry(data.u32(offset), language)
    }
}

fun HbFace.nameString(nameId: Int, language: String? = null): String? =
    hbCallString(
        "ot.name.utf8",
        hbHandle(this),
        nameId.toLong(),
        language?.let { HarfBuzz.backend.languageFromString(it) } ?: 0L,
    )

/** UTF-16 code units without the trailing NUL. [capacity] is a minimum buffer hint. */
fun HbFace.nameUtf16(nameId: Int, language: String? = null, capacity: Int = 256): IntArray =
    hbCallBuffer(
        "ot.name.utf16",
        hbHandle(this),
        nameId.toLong(),
        language?.let { HarfBuzz.backend.languageFromString(it) } ?: 0L,
        capacity.toLong(),
    ).u32s()

/** UTF-32 code units without the trailing NUL. [capacity] is a minimum buffer hint. */
fun HbFace.nameUtf32(nameId: Int, language: String? = null, capacity: Int = 256): IntArray =
    hbCallBuffer(
        "ot.name.utf32",
        hbHandle(this),
        nameId.toLong(),
        language?.let { HarfBuzz.backend.languageFromString(it) } ?: 0L,
        capacity.toLong(),
    ).u32s()

/* ==================== OT metrics / style ==================== */

fun HbFont.otMetricPosition(tag: Int, fallback: Boolean = false): Int? {
    val data = hbCallBuffer(if (fallback) "ot.metrics.position_fallback" else "ot.metrics.position",
        hbHandle(this), tag.toLong())
    return if (data.isEmpty() || data.u32(0) == 0) null else data.i32(4)
}

fun HbFont.otMetricVariation(tag: Int): Float =
    Float.fromBits(hbCall("ot.metrics.variation", hbHandle(this), tag.toLong()).toInt())

fun HbFont.otMetricXVariation(tag: Int): Int =
    hbCall("ot.metrics.x_variation", hbHandle(this), tag.toLong()).toInt()

fun HbFont.otMetricYVariation(tag: Int): Int =
    hbCall("ot.metrics.y_variation", hbHandle(this), tag.toLong()).toInt()

fun HbFont.styleValue(tag: Int): Float =
    Float.fromBits(hbCall("style.value", hbHandle(this), tag.toLong()).toInt())

fun HbFont.styleValue(tag: String): Float = styleValue(HbTag.fromString(tag))

/* ==================== variable fonts ==================== */

data class HbOtVarAxis(
    val axisIndex: Int,
    val tag: Int,
    val nameId: Int,
    val flags: Int,
    val minValue: Float,
    val defaultValue: Float,
    val maxValue: Float,
) {
    val tagString: String get() = HbTag.toString(tag)
}

fun HbFace.hasVariationData(): Boolean = hbCall("ot.var.has_data", hbHandle(this)) != 0L

fun HbFace.otVarAxisCount(): Int = hbCall("ot.var.axis_count", hbHandle(this)).toInt()

fun HbFace.otVarAxes(): List<HbOtVarAxis> {
    val data = hbCallBuffer("ot.var.axis_infos", hbHandle(this))
    return List(data.size / 28) { index ->
        val o = index * 28
        HbOtVarAxis(
            data.u32(o), data.u32(o + 4), data.u32(o + 8), data.u32(o + 12),
            data.f32(o + 16), data.f32(o + 20), data.f32(o + 24),
        )
    }
}

fun HbFace.findVarAxis(tag: Int): HbOtVarAxis? {
    val data = hbCallBuffer("ot.var.find_axis", hbHandle(this), tag.toLong())
    if (data.size < 28) return null
    return HbOtVarAxis(
        data.u32(0), data.u32(4), data.u32(8), data.u32(12),
        data.f32(16), data.f32(20), data.f32(24),
    )
}

fun HbFace.otVarNamedInstanceCount(): Int = hbCall("ot.var.named_instance_count", hbHandle(this)).toInt()

fun HbFace.otVarNamedInstanceSubfamilyNameId(index: Int): Int =
    hbCall("ot.var.named_instance_subfamily_name_id", hbHandle(this), index.toLong()).toInt()

fun HbFace.otVarNamedInstancePostscriptNameId(index: Int): Int =
    hbCall("ot.var.named_instance_postscript_name_id", hbHandle(this), index.toLong()).toInt()

fun HbFace.otVarNamedInstanceDesignCoords(index: Int): FloatArray =
    hbCallBuffer("ot.var.named_instance_coords", hbHandle(this), index.toLong()).f32s()

fun HbFont.varCoordsNormalized(): IntArray =
    hbCallBuffer("font.var_coords_normalized", hbHandle(this)).u32s()

fun HbFont.varCoordsDesign(): FloatArray =
    hbCallBuffer("font.var_coords_design", hbHandle(this)).f32s()

fun HbFont.ptem(): Float = Float.fromBits(hbCall("font.ptem", hbHandle(this)).toInt())
fun HbFont.setPtem(value: Float) {
    hbCall("font.set_ptem", hbHandle(this), value.toRawBits().toLong())
}

fun HbFont.syntheticBold(): Triple<Float, Float, Boolean> {
    val data = hbCallBuffer("font.synthetic_bold", hbHandle(this))
    return Triple(data.f32(0), data.f32(4), data.u32(8) != 0)
}

fun HbFont.syntheticSlant(): Float =
    Float.fromBits(hbCallBuffer("font.synthetic_slant", hbHandle(this)).u32(0))

fun HbFont.useOpenTypeFuncs() {
    hbCall("font.ot_funcs", hbHandle(this))
}

fun HbFont.glyphVOrigin(glyph: Int): HbPoint? {
    val data = hbCallBuffer("font.glyph_v_origin", hbHandle(this), glyph.toLong())
    return if (data.u32(0) == 0) null else HbPoint(data.i32(4), data.i32(8))
}

fun HbFont.extentsForDirection(direction: HbDirection): HbFontExtents {
    val data = hbCallBuffer("font.extents_for_direction", hbHandle(this), direction.value.toLong())
    return HbFontExtents(data.i32(0), data.i32(4), data.i32(8))
}

fun HbFont.glyphHKerning(left: Int, right: Int): Int =
    hbCall("font.glyph_h_kerning", hbHandle(this), left.toLong(), right.toLong()).toInt()

fun HbFont.glyphVKerning(top: Int, bottom: Int): Int =
    hbCall("font.glyph_v_kerning", hbHandle(this), top.toLong(), bottom.toLong()).toInt()

/* ==================== color fonts ==================== */

data class HbOtColorLayer(val glyph: Int, val colorIndex: Int)

fun HbFace.hasColorPalettes(): Boolean = hbCall("ot.color.has_palettes", hbHandle(this)) != 0L
fun HbFace.otColorPaletteCount(): Int = hbCall("ot.color.palette_count", hbHandle(this)).toInt()
fun HbFace.otColorPaletteNameId(index: Int): Int =
    hbCall("ot.color.palette_name_id", hbHandle(this), index.toLong()).toInt()
fun HbFace.otColorPaletteColorNameId(index: Int): Int =
    hbCall("ot.color.palette_color_name_id", hbHandle(this), index.toLong()).toInt()
fun HbFace.otColorPaletteFlags(index: Int): Int =
    hbCall("ot.color.palette_flags", hbHandle(this), index.toLong()).toInt()
fun HbFace.otColorPaletteColors(index: Int): IntArray =
    hbCallBuffer("ot.color.palette_colors", hbHandle(this), index.toLong()).u32s()
fun HbFace.hasColorLayers(): Boolean = hbCall("ot.color.has_layers", hbHandle(this)) != 0L
fun HbFace.otColorGlyphLayers(glyph: Int): List<HbOtColorLayer> {
    val data = hbCallBuffer("ot.color.glyph_layers", hbHandle(this), glyph.toLong())
    return List(data.size / 8) { HbOtColorLayer(data.u32(it * 8), data.u32(it * 8 + 4)) }
}
fun HbFace.hasColorPaint(): Boolean = hbCall("ot.color.has_paint", hbHandle(this)) != 0L
fun HbFace.otColorGlyphHasPaint(glyph: Int): Boolean =
    hbCall("ot.color.glyph_has_paint", hbHandle(this), glyph.toLong()) != 0L
fun HbFace.hasColorSvg(): Boolean = hbCall("ot.color.has_svg", hbHandle(this)) != 0L
fun HbFace.otColorSvgDocumentCount(): Int = hbCall("ot.color.svg_document_count", hbHandle(this)).toInt()
fun HbFace.otColorHasPng(): Boolean = hbCall("ot.color.has_png", hbHandle(this)) != 0L
fun HbFace.otColorGlyphSvgDocumentIndex(glyph: Int): Int? {
    val data = hbCallBuffer("ot.color.svg_document_index", hbHandle(this), glyph.toLong())
    return if (data.size < 4) null else data.u32(0)
}
fun HbFace.otColorGlyphSvgDocumentRange(index: Int): IntRange? {
    val data = hbCallBuffer("ot.color.svg_document_glyph_range", hbHandle(this), index.toLong())
    return if (data.size < 8) null else data.u32(0)..data.u32(4)
}
fun HbFace.otColorGlyphSvg(glyph: Int): HbBlob? {
    val handle = hbCall("ot.color.glyph_svg", hbHandle(this), glyph.toLong())
    return if (handle == 0L) null else HbBlobImpl(HarfBuzz.backend, handle)
}
fun HbFont.otColorGlyphPng(glyph: Int): HbBlob? {
    val handle = hbCall("ot.color.glyph_png", hbHandle(this), glyph.toLong())
    return if (handle == 0L) null else HbBlobImpl(HarfBuzz.backend, handle)
}

/* ==================== math ==================== */

data class HbMathKernEntry(val maxCorrectionHeight: Int, val kernValue: Int)
data class HbMathVariant(val glyph: Int, val advance: Int)
data class HbMathAssemblyPart(
    val glyph: Int,
    val startConnectorLength: Int,
    val endConnectorLength: Int,
    val fullAdvance: Int,
    val flags: Int,
)
data class HbMathAssembly(val italicsCorrection: Int, val parts: List<HbMathAssemblyPart>)

fun HbFace.hasMathData(): Boolean = hbCall("ot.math.has_data", hbHandle(this)) != 0L
fun HbFont.mathConstant(constant: Int): Int =
    hbCall("ot.math.constant", hbHandle(this), constant.toLong()).toInt()
fun HbFont.mathItalicsCorrection(glyph: Int): Int =
    hbCall("ot.math.italics_correction", hbHandle(this), glyph.toLong()).toInt()
fun HbFont.mathTopAccentAttachment(glyph: Int): Int =
    hbCall("ot.math.top_accent_attachment", hbHandle(this), glyph.toLong()).toInt()
fun HbFace.isMathExtendedShape(glyph: Int): Boolean =
    hbCall("ot.math.is_extended_shape", hbHandle(this), glyph.toLong()) != 0L
fun HbFont.mathKernings(glyph: Int, kern: Int): List<HbMathKernEntry> {
    val data = hbCallBuffer("ot.math.kernings", hbHandle(this), glyph.toLong(), kern.toLong())
    return List(data.size / 8) { HbMathKernEntry(data.i32(it * 8), data.i32(it * 8 + 4)) }
}
fun HbFont.mathGlyphKerning(glyph: Int, kern: Int, correctionHeight: Int): Int =
    hbCall("ot.math.glyph_kerning", hbHandle(this), glyph.toLong(), kern.toLong(), correctionHeight.toLong()).toInt()
fun HbFont.mathVariants(glyph: Int, direction: HbDirection): List<HbMathVariant> {
    val data = hbCallBuffer("ot.math.variants", hbHandle(this), glyph.toLong(), direction.value.toLong())
    return List(data.size / 8) { HbMathVariant(data.u32(it * 8), data.i32(it * 8 + 4)) }
}
fun HbFont.mathMinConnectorOverlap(direction: HbDirection): Int =
    hbCall("ot.math.min_connector_overlap", hbHandle(this), direction.value.toLong()).toInt()
fun HbFont.mathAssembly(glyph: Int, direction: HbDirection): HbMathAssembly {
    val data = hbCallBuffer("ot.math.assembly", hbHandle(this), glyph.toLong(), direction.value.toLong())
    val italics = if (data.size >= 4) data.i32(0) else 0
    val parts = List((data.size - 4).coerceAtLeast(0) / 20) {
        val o = 4 + it * 20
        HbMathAssemblyPart(data.u32(o), data.i32(o + 4), data.i32(o + 8), data.i32(o + 12), data.u32(o + 16))
    }
    return HbMathAssembly(italics, parts)
}

object HbMathConstant {
    const val SCRIPT_PERCENT_SCALE_DOWN = 0
    const val SCRIPT_SCRIPT_PERCENT_SCALE_DOWN = 1
    const val DELIMITED_SUB_FORMULA_MIN_HEIGHT = 2
    const val DISPLAY_OPERATOR_MIN_HEIGHT = 3
    const val MATH_LEADING = 4
    const val AXIS_HEIGHT = 5
    const val ACCENT_BASE_HEIGHT = 6
    const val FLATTENED_ACCENT_BASE_HEIGHT = 7
    const val SUBSCRIPT_SHIFT_DOWN = 8
    const val SUBSCRIPT_TOP_MAX = 9
    const val SUBSCRIPT_BASELINE_DROP_MIN = 10
    const val SUPERSCRIPT_SHIFT_UP = 11
    const val SUPERSCRIPT_SHIFT_UP_CRAMPED = 12
    const val SUPERSCRIPT_BOTTOM_MIN = 13
    const val SUPERSCRIPT_BASELINE_DROP_MAX = 14
    const val SUB_SUPERSCRIPT_GAP_MIN = 15
    const val SUPERSCRIPT_BOTTOM_MAX_WITH_SUBSCRIPT = 16
    const val SPACE_AFTER_SCRIPT = 17
    const val UPPER_LIMIT_GAP_MIN = 18
    const val UPPER_LIMIT_BASELINE_RISE_MIN = 19
    const val LOWER_LIMIT_GAP_MIN = 20
    const val LOWER_LIMIT_BASELINE_DROP_MIN = 21
    const val STACK_TOP_SHIFT_UP = 22
    const val STACK_TOP_DISPLAY_STYLE_SHIFT_UP = 23
    const val STACK_BOTTOM_SHIFT_DOWN = 24
    const val STACK_BOTTOM_DISPLAY_STYLE_SHIFT_DOWN = 25
    const val STACK_GAP_MIN = 26
    const val STACK_DISPLAY_STYLE_GAP_MIN = 27
    const val STRETCH_STACK_TOP_SHIFT_UP = 28
    const val STRETCH_STACK_BOTTOM_SHIFT_DOWN = 29
    const val STRETCH_STACK_GAP_ABOVE_MIN = 30
    const val STRETCH_STACK_GAP_BELOW_MIN = 31
    const val FRACTION_NUMERATOR_SHIFT_UP = 32
    const val FRACTION_NUMERATOR_DISPLAY_STYLE_SHIFT_UP = 33
    const val FRACTION_DENOMINATOR_SHIFT_DOWN = 34
    const val FRACTION_DENOMINATOR_DISPLAY_STYLE_SHIFT_DOWN = 35
    const val FRACTION_NUMERATOR_GAP_MIN = 36
    const val FRACTION_NUM_DISPLAY_STYLE_GAP_MIN = 37
    const val FRACTION_RULE_THICKNESS = 38
    const val FRACTION_DENOMINATOR_GAP_MIN = 39
    const val FRACTION_DENOM_DISPLAY_STYLE_GAP_MIN = 40
    const val SKEWED_FRACTION_HORIZONTAL_GAP = 41
    const val SKEWED_FRACTION_VERTICAL_GAP = 42
    const val OVERBAR_VERTICAL_GAP = 43
    const val OVERBAR_RULE_THICKNESS = 44
    const val OVERBAR_EXTRA_ASCENDER = 45
    const val UNDERBAR_VERTICAL_GAP = 46
    const val UNDERBAR_RULE_THICKNESS = 47
    const val UNDERBAR_EXTRA_DESCENDER = 48
    const val RADICAL_VERTICAL_GAP = 49
    const val RADICAL_DISPLAY_STYLE_VERTICAL_GAP = 50
    const val RADICAL_RULE_THICKNESS = 51
    const val RADICAL_EXTRA_ASCENDER = 52
    const val RADICAL_KERN_BEFORE_DEGREE = 53
    const val RADICAL_KERN_AFTER_DEGREE = 54
    const val RADICAL_DEGREE_BOTTOM_RAISE_PERCENT = 55
}

object HbMathKern {
    const val TOP_RIGHT = 0
    const val TOP_LEFT = 1
    const val BOTTOM_RIGHT = 2
    const val BOTTOM_LEFT = 3
}

/* ==================== AAT ==================== */

data class HbAatSelectorInfo(val nameId: Int, val enableSelector: Int, val disableSelector: Int)

fun HbFace.hasAatSubstitution(): Boolean = hbCall("ot.aat.has_substitution", hbHandle(this)) != 0L
fun HbFace.hasAatPositioning(): Boolean = hbCall("ot.aat.has_positioning", hbHandle(this)) != 0L
fun HbFace.hasAatTracking(): Boolean = hbCall("ot.aat.has_tracking", hbHandle(this)) != 0L
fun HbFace.aatFeatureTypes(): IntArray =
    hbCallBuffer("ot.aat.feature_types", hbHandle(this)).u32s()
fun HbFace.aatFeatureTypeNameId(featureType: Int): Int =
    hbCall("ot.aat.feature_type_name_id", hbHandle(this), featureType.toLong()).toInt()
fun HbFace.aatSelectors(featureType: Int): Pair<Int, List<HbAatSelectorInfo>> {
    val data = hbCallBuffer("ot.aat.selectors", hbHandle(this), featureType.toLong())
    if (data.size < 4) return 0 to emptyList()
    val defaultIndex = data.u32(0)
    val selectors = List((data.size - 4) / 12) {
        val o = 4 + it * 12
        HbAatSelectorInfo(data.u32(o), data.u32(o + 4), data.u32(o + 8))
    }
    return defaultIndex to selectors
}

/* ==================== OT layout ==================== */

object HbOtLayoutTable {
    val GSUB: Int get() = HbTag.fromString("GSUB")
    val GPOS: Int get() = HbTag.fromString("GPOS")
    val GDEF: Int get() = HbTag.fromString("GDEF")
}

object HbOtLayoutGlyphClass {
    const val UNCLASSIFIED = 0
    const val BASE_GLYPH = 1
    const val LIGATURE = 2
    const val MARK = 3
    const val COMPONENT = 4
}

object HbOtLayoutBaselineTag {
    val ROMAN = HbTag.fromString("romn")
    val HANGING = HbTag.fromString("hang")
    val IDEO_FACE_BOTTOM_OR_LEFT = HbTag.fromString("icfb")
    val IDEO_FACE_TOP_OR_RIGHT = HbTag.fromString("icft")
    val IDEO_FACE_CENTRAL = HbTag.fromString("Icfc")
    val IDEO_EMBOX_BOTTOM_OR_LEFT = HbTag.fromString("ideo")
    val IDEO_EMBOX_TOP_OR_RIGHT = HbTag.fromString("idtp")
    val IDEO_EMBOX_CENTRAL = HbTag.fromString("Idce")

    /** Alias for [IDEO_EMBOX_BOTTOM_OR_LEFT]. */
    val IDEOGRAPHIC = IDEO_EMBOX_BOTTOM_OR_LEFT
    val MATH = HbTag.fromString("math")
}

fun HbFace.otLayoutScriptTags(table: Int): IntArray =
    hbCallBuffer("ot.layout.script_tags", hbHandle(this), table.toLong()).u32s()

fun HbFace.otLayoutFeatureTags(table: Int): IntArray =
    hbCallBuffer("ot.layout.feature_tags", hbHandle(this), table.toLong()).u32s()

fun HbFace.otLayoutLanguageTags(table: Int, scriptIndex: Int): IntArray =
    hbCallBuffer("ot.layout.language_tags", hbHandle(this), table.toLong(), scriptIndex.toLong()).u32s()

fun HbFace.otLayoutLookupCount(table: Int): Int =
    hbCall("ot.layout.lookup_count", hbHandle(this), table.toLong()).toInt()

fun HbFace.hasOtLayoutGlyphClasses(): Boolean =
    hbCall("ot.layout.has_glyph_classes", hbHandle(this)) != 0L

fun HbFace.otLayoutGlyphClass(glyph: Int): Int =
    hbCall("ot.layout.glyph_class", hbHandle(this), glyph.toLong()).toInt()

fun HbFace.otLayoutGlyphsInClass(klass: Int): HbSet {
    val handle = hbCall("ot.layout.glyphs_in_class", hbHandle(this), klass.toLong())
    return HbSetImpl(HarfBuzz.backend, handle)
}

fun HbFace.otLayoutAttachPoints(glyph: Int): IntArray =
    hbCallBuffer("ot.layout.attach_points", hbHandle(this), glyph.toLong()).u32s()

fun HbFont.otLayoutLigatureCarets(direction: HbDirection, glyph: Int): IntArray {
    val data = hbCallBuffer("ot.layout.ligature_carets", hbHandle(this), direction.value.toLong(), glyph.toLong())
    return IntArray(data.size / 4) { data.i32(it * 4) }
}

fun HbFace.otLayoutFeatureIndexes(table: Int, scriptIndex: Int, languageIndex: Int): IntArray =
    hbCallBuffer(
        "ot.layout.feature_indexes", hbHandle(this),
        table.toLong(), scriptIndex.toLong(), languageIndex.toLong(),
    ).u32s()

fun HbFace.otLayoutFeatureLookups(table: Int, featureIndex: Int): IntArray =
    hbCallBuffer("ot.layout.feature_lookups", hbHandle(this), table.toLong(), featureIndex.toLong()).u32s()

fun HbFace.otLayoutFeatureVariationsLookups(table: Int, featureIndex: Int, variationsIndex: Int): IntArray =
    hbCallBuffer(
        "ot.layout.feature_variations_lookups", hbHandle(this),
        table.toLong(), featureIndex.toLong(), variationsIndex.toLong(),
    ).u32s()

fun HbFace.otLayoutLookupAlternates(lookupIndex: Int, glyph: Int): IntArray =
    hbCallBuffer(
        "ot.layout.lookup_alternates", hbHandle(this),
        lookupIndex.toLong(), glyph.toLong(),
    ).u32s()

fun HbFace.otLayoutSizeParams(): HbOtSizeParams? {
    val data = hbCallBuffer("ot.layout.size_params", hbHandle(this))
    if (data.size < 20) return null
    return HbOtSizeParams(data.u32(0), data.u32(4), data.u32(8), data.u32(12), data.u32(16))
}

data class HbOtSizeParams(
    val designSize: Int,
    val subfamilyId: Int,
    val subfamilyNameId: Int,
    val rangeStart: Int,
    val rangeEnd: Int,
)

data class HbOtFeatureNameIds(
    val labelId: Int,
    val tooltipId: Int,
    val sampleId: Int,
    val namedParameterCount: Int,
    val firstParameterId: Int,
)

fun HbFace.otLayoutFeatureNameIds(table: Int, featureIndex: Int): HbOtFeatureNameIds? {
    val data = hbCallBuffer(
        "ot.layout.feature_name_ids", hbHandle(this), table.toLong(), featureIndex.toLong(),
    )
    if (data.size < 20) return null
    return HbOtFeatureNameIds(data.u32(0), data.u32(4), data.u32(8), data.u32(12), data.u32(16))
}

fun HbFace.otLayoutFeatureCharacters(table: Int, featureIndex: Int): IntArray =
    hbCallBuffer(
        "ot.layout.feature_characters", hbHandle(this), table.toLong(), featureIndex.toLong(),
    ).u32s()

fun HbFont.otLayoutBaseline(baseline: Int, direction: HbDirection, scriptTag: Int, languageTag: Int): Int? {
    val data = hbCallBuffer(
        "ot.layout.baseline", hbHandle(this),
        baseline.toLong(), direction.value.toLong(), scriptTag.toLong(), languageTag.toLong(),
    )
    return if (data.size < 4) null else data.i32(0)
}

fun HbFace.otLayoutExtenderGlyphs(script: Int, language: String? = null): IntArray =
    hbCallBuffer(
        "ot.layout.extender_glyphs", hbHandle(this),
        script.toLong(), language?.let { HarfBuzz.backend.languageFromString(it) } ?: 0L,
    ).u32s()

fun HbFont.otLayoutFontExtents(direction: HbDirection, scriptTag: Int, languageTag: Int): HbFontExtents? {
    val data = hbCallBuffer(
        "ot.layout.font_extents", hbHandle(this),
        direction.value.toLong(), scriptTag.toLong(), languageTag.toLong(),
    )
    return if (data.size < 12) null else HbFontExtents(data.i32(0), data.i32(4), data.i32(8))
}

fun HbFont.otLayoutOpticalBound(lookupIndex: Int, direction: HbDirection, glyph: Int): Int =
    hbCall(
        "ot.layout.optical_bound", hbHandle(this),
        lookupIndex.toLong(), direction.value.toLong(), glyph.toLong(),
    ).toInt()

fun HbFace.hasOtLayoutSubstitution(): Boolean = hbCall("ot.layout.has_substitution", hbHandle(this)) != 0L
fun HbFace.hasOtLayoutPositioning(): Boolean = hbCall("ot.layout.has_positioning", hbHandle(this)) != 0L

fun HbFace.otLayoutCollectFeatures(table: Int): HbSet {
    val set = HbSet.create()
    hbCall("ot.layout.collect_features", hbHandle(this), table.toLong(), hbHandle(set))
    return set
}

fun HbFace.otLayoutCollectLookups(table: Int): HbSet {
    val set = HbSet.create()
    hbCall("ot.layout.collect_lookups", hbHandle(this), table.toLong(), hbHandle(set))
    return set
}

fun HbFont.otLayoutHorizontalBaselineTag(script: Int): Int =
    hbCall0("ot.layout.horizontal_baseline_tag", script.toLong()).toInt()

fun HbFace.otTagToScript(tag: Int): Int = hbCall0("ot.layout.tag_to_script", tag.toLong()).toInt()
fun HbFace.otTagToLanguage(tag: Int): String? {
    val handle = hbCall0("ot.layout.tag_to_language", tag.toLong())
    return if (handle == 0L) null else HarfBuzz.backend.languageToString(handle)
}

/* ==================== subset ==================== */

object HbSubsetFlags {
    const val DEFAULT = 0x00000000
    const val NO_HINTING = 0x00000001
    const val RETAIN_GIDS = 0x00000002
    const val DESUBROUTINIZE = 0x00000004
    const val NAME_LEGACY = 0x00000008
    const val SET_OVERLAPS_FLAG = 0x00000010
    const val PASSTHROUGH_UNRECOGNIZED = 0x00000020
    const val NOTDEF_OUTLINE = 0x00000040
    const val GLYPH_NAMES = 0x00000080
    const val NO_PRUNE_UNICODE_RANGES = 0x00000100
    const val NO_LAYOUT_CLOSURE = 0x00000200
    const val OPTIMIZE_IUP_DELTAS = 0x00000400
    const val NO_BIDI_CLOSURE = 0x00000800
    const val DOWNGRADE_CFF2 = 0x00004000
    const val CFF_IDENTITY_CHARSET = 0x00008000
}

object HbSubsetSet {
    const val GLYPH_INDEX = 0
    const val UNICODE = 1
    const val NO_SUBSET_TABLE_TAG = 2
    const val DROP_TABLE_TAG = 3
    const val NAME_ID = 4
    const val NAME_LANG_ID = 5
    const val LAYOUT_FEATURE_TAG = 6
    const val LAYOUT_SCRIPT_TAG = 7
}

class HbSubsetInput internal constructor(handle: Long) : AutoCloseable {
    private var handleRef: Long = handle

    private val handle: Long
        get() {
            check(handleRef != 0L) { "HbSubsetInput is closed" }
            return handleRef
        }

    fun unicodeSet(): HbSet =
        HbSetImpl(HarfBuzz.backend, hbCall("subset.input_unicode_set", handle))

    fun glyphSet(): HbSet =
        HbSetImpl(HarfBuzz.backend, hbCall("subset.input_glyph_set", handle))

    fun set(setType: Int): HbSet =
        HbSetImpl(HarfBuzz.backend, hbCall("subset.input_set", handle, setType.toLong()))

    fun oldToNewGlyphMapping(): HbMap =
        HbMapImpl(HarfBuzz.backend, hbCall("subset.input_old_to_new_map", handle))

    var flags: Int
        get() = hbCall("subset.input_flags", handle).toInt()
        set(value) {
            hbCall("subset.input_set_flags", handle, value.toLong())
        }

    fun keepEverything() {
        hbCall("subset.input_keep_everything", handle)
    }

    fun pinAllAxesToDefault(face: HbFace): Boolean =
        hbCall("subset.input_pin_all_axes", handle, hbHandle(face)) != 0L

    fun pinAxisToDefault(face: HbFace, axisTag: Int): Boolean =
        hbCall("subset.input_pin_axis_default", handle, hbHandle(face), axisTag.toLong()) != 0L

    fun pinAxisLocation(face: HbFace, axisTag: Int, value: Float): Boolean =
        hbCall(
            "subset.input_pin_axis_location", handle, hbHandle(face), axisTag.toLong(), value.toRawBits().toLong(),
        ) != 0L

    fun axisRangeToString(axisTag: Int): String? =
        hbCallString("subset.axis_range_to_string", handle, axisTag.toLong())

    fun reference(): HbSubsetInput =
        HbSubsetInput(hbCall("subset.input_reference", handle))

    internal fun nativeHandle(): Long = handle

    override fun close() {
        val current = handleRef
        handleRef = 0L
        if (current != 0L) hbCall("subset.input_destroy", current)
    }

    companion object {
        fun create(): HbSubsetInput {
            val handle = hbCall("subset.input_create", 0)
            require(handle != 0L) { "Unable to create HarfBuzz subset input" }
            return HbSubsetInput(handle)
        }
    }
}

class HbSubsetPlan internal constructor(handle: Long) : AutoCloseable {
    private var handleRef: Long = handle

    private val handle: Long
        get() {
            check(handleRef != 0L) { "HbSubsetPlan is closed" }
            return handleRef
        }

    fun oldToNewGlyphMapping(): HbMap =
        HbMapImpl(HarfBuzz.backend, hbCall("subset.plan_old_to_new", handle))

    fun newToOldGlyphMapping(): HbMap =
        HbMapImpl(HarfBuzz.backend, hbCall("subset.plan_new_to_old", handle))

    fun unicodeToOldGlyphMapping(): HbMap =
        HbMapImpl(HarfBuzz.backend, hbCall("subset.plan_unicode_to_old", handle))

    fun execute(): HbFace? {
        val face = hbCall("subset.plan_execute", handle)
        return if (face == 0L) null else HbFaceImpl(HarfBuzz.backend, face, null)
    }

    fun reference(): HbSubsetPlan = HbSubsetPlan(hbCall("subset.plan_reference", handle))

    override fun close() {
        val current = handleRef
        handleRef = 0L
        if (current != 0L) hbCall("subset.plan_destroy", current)
    }

    companion object {
        fun create(face: HbFace, input: HbSubsetInput): HbSubsetPlan? {
            val handle = hbCall("subset.plan_create", hbHandle(face), input.nativeHandle())
            return if (handle == 0L) null else HbSubsetPlan(handle)
        }
    }
}

object HbSubset {
    fun input(): HbSubsetInput = HbSubsetInput.create()

    fun subset(face: HbFace, input: HbSubsetInput): HbFace? {
        val handle = hbCall("subset.or_fail", hbHandle(face), input.nativeHandle())
        return if (handle == 0L) null else HbFaceImpl(HarfBuzz.backend, handle, null)
    }

    fun preprocess(face: HbFace): HbFace? {
        val handle = hbCall("subset.preprocess", hbHandle(face))
        return if (handle == 0L) null else HbFaceImpl(HarfBuzz.backend, handle, null)
    }
}

class HbFaceBuilder internal constructor(handle: Long) : AutoCloseable {
    private var handleRef: Long = handle

    private val handle: Long
        get() {
            check(handleRef != 0L) { "HbFaceBuilder is closed" }
            return handleRef
        }

    fun addTable(tag: Int, blob: HbBlob): Boolean =
        hbCall("face.builder_add_table", handle, tag.toLong(), hbHandle(blob)) != 0L

    fun addTable(tag: Int, bytes: ByteArray): Boolean =
        HbBlob.fromBytes(bytes).use { addTable(tag, it) }

    fun addTable(tag: String, bytes: ByteArray): Boolean =
        addTable(HbTag.fromString(tag), bytes)

    /** Builds a face and transfers ownership of the builder's native object. */
    fun build(): HbFace {
        val current = handleRef
        check(current != 0L) { "HbFaceBuilder is closed" }
        handleRef = 0L
        return HbFaceImpl(HarfBuzz.backend, current, null)
    }

    override fun close() {
        val current = handleRef
        handleRef = 0L
        if (current != 0L) HarfBuzz.backend.faceDestroy(current)
    }

    companion object {
        fun create(): HbFaceBuilder {
            val handle = hbCall("face.builder_create", 0)
            check(handle != 0L) { "Unable to create HarfBuzz face builder" }
            return HbFaceBuilder(handle)
        }
    }
}

/* ==================== set / map ==================== */

fun HbSet.copySet(): HbSet =
    HbSetImpl(HarfBuzz.backend, hbCall("set.copy", hbHandle(this)))

fun HbSet.intersects(other: HbSet): Boolean =
    hbCall("set.intersects", hbHandle(this), hbHandle(other)) != 0L

fun HbSet.isSubsetOf(other: HbSet): Boolean =
    hbCall("set.is_subset", hbHandle(this), hbHandle(other)) != 0L

fun HbSet.symmetricDifference(other: HbSet) {
    hbCall("set.symmetric_difference", hbHandle(this), hbHandle(other))
}

fun HbSet.hashCodeValue(): Int = hbCall("set.hash", hbHandle(this)).toInt()

fun HbSet.previous(codepoint: Int): Int? {
    val data = hbCallBuffer("set.previous", hbHandle(this), codepoint.toLong())
    return if (data.isEmpty()) null else data.u32(0)
}

fun HbMap.copyMap(): HbMap =
    HbMapImpl(HarfBuzz.backend, hbCall("map.copy", hbHandle(this)))

fun HbMap.hashCodeValue(): Int = hbCall("map.hash", hbHandle(this)).toInt()

fun HbMap.update(other: HbMap) {
    hbCall("map.update", hbHandle(this), hbHandle(other))
}

fun HbMap.allocationSuccessful(): Boolean =
    hbCall("map.allocation_successful", hbHandle(this)) != 0L

fun HbSet.allocationSuccessful(): Boolean =
    hbCall("set.allocation_successful", hbHandle(this)) != 0L

/* ==================== blob / face ==================== */

val HbBlob.isImmutable: Boolean get() = hbCall("blob.immutable", hbHandle(this)) != 0L
fun HbBlob.makeImmutable() { hbCall("blob.make_immutable", hbHandle(this)) }

val HbFace.isImmutable: Boolean get() = hbCall("face.immutable", hbHandle(this)) != 0L
fun HbFace.makeImmutable() { hbCall("face.make_immutable", hbHandle(this)) }

fun HbFace.collectUnicodes(): HbSet = HbSet.create().also {
    hbCall("face.collect_unicodes", hbHandle(this), hbHandle(it))
}

fun HbFace.collectVariationSelectors(): HbSet = HbSet.create().also {
    hbCall("face.collect_variation_selectors", hbHandle(this), hbHandle(it))
}

fun HbFace.collectVariationUnicodes(variationSelector: Int): HbSet = HbSet.create().also {
    hbCall("face.collect_variation_unicodes", hbHandle(this), variationSelector.toLong(), hbHandle(it))
}

fun HarfBuzz.faceCount(blob: HbBlob): Int =
    hbCall("face.count", hbHandle(blob)).toInt()

/* ==================== buffer ==================== */

fun HbBuffer.reverse() { hbCall("buffer.reverse", hbHandle(this)) }
fun HbBuffer.reverseClusters() { hbCall("buffer.reverse_clusters", hbHandle(this)) }
fun HbBuffer.reverseRange(start: Int, end: Int) {
    hbCall("buffer.reverse_range", hbHandle(this), start.toLong(), end.toLong())
}
fun HbBuffer.normalizeGlyphs() { hbCall("buffer.normalize_glyphs", hbHandle(this)) }
fun HbBuffer.append(source: HbBuffer, start: Int = 0, end: Int = -1) {
    hbCall("buffer.append", hbHandle(this), hbHandle(source), start.toLong(), end.toLong())
}
var HbBuffer.invisibleGlyph: Int
    get() = hbCall("buffer.invisible_glyph", hbHandle(this)).toInt()
    set(value) { hbCall("buffer.set_invisible_glyph", hbHandle(this), value.toLong()) }
var HbBuffer.notFoundGlyph: Int
    get() = hbCall("buffer.not_found_glyph", hbHandle(this)).toInt()
    set(value) { hbCall("buffer.set_not_found_glyph", hbHandle(this), value.toLong()) }

/* ==================== shape plan ==================== */

fun HbShapePlan.featureTags(): IntArray =
    hbCallBuffer("ot.shape.feature_tags", hbHandle(this)).u32s()

/* ==================== outlines ==================== */

sealed interface HbPathCommand {
    data class MoveTo(val x: Float, val y: Float) : HbPathCommand
    data class LineTo(val x: Float, val y: Float) : HbPathCommand
    data class QuadTo(val controlX: Float, val controlY: Float, val x: Float, val y: Float) : HbPathCommand
    data class CubicTo(
        val control1X: Float,
        val control1Y: Float,
        val control2X: Float,
        val control2Y: Float,
        val x: Float,
        val y: Float,
    ) : HbPathCommand
    data object ClosePath : HbPathCommand
}

fun HbFont.drawPath(glyph: Int): List<HbPathCommand> {
    val data = hbCallBuffer("font.draw_path", hbHandle(this), glyph.toLong())
    val commands = ArrayList<HbPathCommand>()
    var offset = 0
    while (offset + 4 <= data.size) {
        when (val op = data.u32(offset)) {
            0 -> { commands += HbPathCommand.MoveTo(data.f32(offset + 4), data.f32(offset + 8)); offset += 12 }
            1 -> { commands += HbPathCommand.LineTo(data.f32(offset + 4), data.f32(offset + 8)); offset += 12 }
            2 -> {
                commands += HbPathCommand.QuadTo(
                    data.f32(offset + 4), data.f32(offset + 8), data.f32(offset + 12), data.f32(offset + 16),
                )
                offset += 20
            }
            3 -> {
                commands += HbPathCommand.CubicTo(
                    data.f32(offset + 4), data.f32(offset + 8), data.f32(offset + 12),
                    data.f32(offset + 16), data.f32(offset + 20), data.f32(offset + 24),
                )
                offset += 28
            }
            4 -> { commands += HbPathCommand.ClosePath; offset += 4 }
            else -> return commands
        }
    }
    return commands
}

fun HbFont.glyphAdvanceForDirection(glyph: Int, direction: HbDirection): HbPoint {
    val data = hbCallBuffer("font.advance_for_direction", hbHandle(this), glyph.toLong(), direction.value.toLong())
    return HbPoint(data.i32(0), data.i32(4))
}

fun HbFont.glyphOriginForDirection(glyph: Int, direction: HbDirection): HbPoint {
    val data = hbCallBuffer("font.origin_for_direction", hbHandle(this), glyph.toLong(), direction.value.toLong())
    return HbPoint(data.i32(0), data.i32(4))
}

fun HbFace.otLayoutFindScript(table: Int, scriptTag: Int): Int? {
    val data = hbCallBuffer("ot.layout.find_script", hbHandle(this), table.toLong(), scriptTag.toLong())
    return if (data.size < 4) null else data.u32(0)
}

fun HbFace.otLayoutRequiredFeature(
    table: Int,
    scriptIndex: Int,
    languageIndex: Int,
): Pair<Int, Int>? {
    val data = hbCallBuffer(
        "ot.layout.required_feature", hbHandle(this),
        table.toLong(), scriptIndex.toLong(), languageIndex.toLong(),
    )
    return if (data.size < 8) null else data.u32(0) to data.u32(4)
}

fun HbFace.otLayoutFindFeature(
    table: Int,
    scriptIndex: Int,
    languageIndex: Int,
    featureTag: Int,
): Int? {
    val data = hbCallBuffer(
        "ot.layout.find_feature", hbHandle(this),
        table.toLong(), scriptIndex.toLong(), languageIndex.toLong(), featureTag.toLong(),
    )
    return if (data.size < 4) null else data.u32(0)
}

/* ==================== paint tree ==================== */

data class HbColorStop(val offset: Float, val isForeground: Boolean, val color: HbColor)

data class HbColorLine(val extend: Int, val stops: List<HbColorStop>)

sealed interface HbPaintOp {
    data class PushTransform(
        val xx: Float,
        val yx: Float,
        val xy: Float,
        val yy: Float,
        val dx: Float,
        val dy: Float,
    ) : HbPaintOp
    data object PopTransform : HbPaintOp
    data class ColorGlyph(val glyph: Int) : HbPaintOp
    data class FillGlyph(val glyph: Int, val isForeground: Boolean, val color: HbColor) : HbPaintOp
    data class PushClipGlyph(val glyph: Int) : HbPaintOp
    data class PushClipRectangle(val xMin: Float, val yMin: Float, val xMax: Float, val yMax: Float) : HbPaintOp
    data object PushClipPathStart : HbPaintOp
    data object PushClipPathEnd : HbPaintOp
    data object PopClip : HbPaintOp
    data class Color(val isForeground: Boolean, val color: HbColor) : HbPaintOp
    data class LinearGradient(
        val colorLine: HbColorLine,
        val x0: Float,
        val y0: Float,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
    ) : HbPaintOp
    data class RadialGradient(
        val colorLine: HbColorLine,
        val x0: Float,
        val y0: Float,
        val r0: Float,
        val x1: Float,
        val y1: Float,
        val r1: Float,
    ) : HbPaintOp
    data class SweepGradient(
        val colorLine: HbColorLine,
        val x0: Float,
        val y0: Float,
        val startAngle: Float,
        val endAngle: Float,
    ) : HbPaintOp
    data object PushGroup : HbPaintOp
    data class PushGroupFor(val mode: Int) : HbPaintOp
    data class PopGroup(val mode: Int) : HbPaintOp
    data class Image(
        val format: Int,
        val width: Int,
        val height: Int,
        val slant: Float,
        val extents: HbGlyphExtents?,
        val bytes: ByteArray,
    ) : HbPaintOp {
        override fun equals(other: Any?): Boolean =
            other is Image && format == other.format && width == other.width &&
                height == other.height && slant == other.slant && extents == other.extents &&
                bytes.contentEquals(other.bytes)

        override fun hashCode(): Int {
            var result = format
            result = 31 * result + width
            result = 31 * result + height
            result = 31 * result + slant.hashCode()
            result = 31 * result + (extents?.hashCode() ?: 0)
            result = 31 * result + bytes.contentHashCode()
            return result
        }
    }
    data class DrawPath(val command: HbPathCommand) : HbPaintOp
}

private class PaintReader(private val data: ByteArray) {
    var offset: Int = 0

    fun u32(): Int = data.u32(offset).also { offset += 4 }
    fun i32(): Int = data.i32(offset).also { offset += 4 }
    fun f32(): Float = data.f32(offset).also { offset += 4 }
    fun hasMore(): Boolean = offset + 4 <= data.size

    fun colorLine(): HbColorLine {
        val extend = u32()
        val count = u32()
        return HbColorLine(
            extend,
            List(count) {
                HbColorStop(f32(), u32() != 0, HbColor(u32().toUInt()))
            },
        )
    }

    fun pathCommand(): HbPathCommand = when (val op = u32()) {
        0 -> HbPathCommand.MoveTo(f32(), f32())
        1 -> HbPathCommand.LineTo(f32(), f32())
        2 -> HbPathCommand.QuadTo(f32(), f32(), f32(), f32())
        3 -> HbPathCommand.CubicTo(f32(), f32(), f32(), f32(), f32(), f32())
        else -> HbPathCommand.ClosePath
    }
}

fun HbFont.paintGlyph(glyph: Int, paletteIndex: Int = 0, foreground: Int = 0): List<HbPaintOp> {
    val data = hbCallBuffer(
        "font.paint_glyph", hbHandle(this), glyph.toLong(), paletteIndex.toLong(), foreground.toLong(),
    )
    val reader = PaintReader(data)
    val ops = ArrayList<HbPaintOp>()
    while (reader.hasMore()) {
        when (val op = reader.u32()) {
            10 -> ops += HbPaintOp.PushTransform(
                reader.f32(), reader.f32(), reader.f32(), reader.f32(), reader.f32(), reader.f32(),
            )
            11 -> ops += HbPaintOp.PopTransform
            12 -> ops += HbPaintOp.ColorGlyph(reader.u32())
            13 -> ops += HbPaintOp.FillGlyph(reader.u32(), reader.u32() != 0, HbColor(reader.u32().toUInt()))
            14 -> ops += HbPaintOp.PushClipGlyph(reader.u32())
            15 -> ops += HbPaintOp.PushClipRectangle(reader.f32(), reader.f32(), reader.f32(), reader.f32())
            16 -> ops += HbPaintOp.PushClipPathStart
            17 -> ops += HbPaintOp.PushClipPathEnd
            18 -> ops += HbPaintOp.PopClip
            19 -> ops += HbPaintOp.Color(reader.u32() != 0, HbColor(reader.u32().toUInt()))
            20 -> ops += HbPaintOp.LinearGradient(
                reader.colorLine(), reader.f32(), reader.f32(), reader.f32(),
                reader.f32(), reader.f32(), reader.f32(),
            )
            21 -> ops += HbPaintOp.RadialGradient(
                reader.colorLine(), reader.f32(), reader.f32(), reader.f32(),
                reader.f32(), reader.f32(), reader.f32(),
            )
            22 -> ops += HbPaintOp.SweepGradient(
                reader.colorLine(), reader.f32(), reader.f32(), reader.f32(), reader.f32(),
            )
            23 -> ops += HbPaintOp.PushGroup
            24 -> ops += HbPaintOp.PushGroupFor(reader.u32())
            25 -> ops += HbPaintOp.PopGroup(reader.u32())
            26 -> {
                val format = reader.u32()
                val width = reader.u32()
                val height = reader.u32()
                val slant = reader.f32()
                val hasExtents = reader.u32() != 0
                val extents = if (hasExtents) {
                    HbGlyphExtents(reader.i32(), reader.i32(), reader.i32(), reader.i32())
                } else {
                    null
                }
                val length = reader.u32()
                val start = reader.offset
                reader.offset += length
                ops += HbPaintOp.Image(
                    format, width, height, slant, extents,
                    data.copyOfRange(start, minOf(start + length, data.size)),
                )
            }
            0, 1, 2, 3, 4 -> {
                reader.offset -= 4
                ops += HbPaintOp.DrawPath(reader.pathCommand())
            }
            else -> return ops
        }
    }
    return ops
}

/* ==================== common convenience ==================== */

val HarfBuzz.defaultLanguage: String
    get() = HarfBuzz.backend.languageToString(hbCall0("common.language_default"))

fun HarfBuzz.languageMatches(first: String, second: String): Boolean =
    hbCall0(
        "common.language_matches",
        HarfBuzz.backend.languageFromString(first),
        HarfBuzz.backend.languageFromString(second),
    ) != 0L

fun HbDirection.toStringValue(): String =
    hbCallString("common.direction_to_string", value.toLong()) ?: ""

fun HarfBuzz.scriptFromIso15924Tag(tag: Int): Int =
    hbCall0("common.script_from_iso15924_tag", tag.toLong()).toInt()

fun HarfBuzz.scriptToIso15924Tag(script: Int): Int =
    hbCall0("common.script_to_iso15924_tag", script.toLong()).toInt()

fun HbBuffer.Companion.createSimilar(source: HbBuffer): HbBuffer =
    HbBufferImpl(HarfBuzz.backend, hbCall("buffer.create_similar", hbHandle(source)))
