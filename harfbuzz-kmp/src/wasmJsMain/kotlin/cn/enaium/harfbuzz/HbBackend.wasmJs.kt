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

@file:OptIn(kotlin.js.ExperimentalJsExport::class)

package cn.enaium.harfbuzz

import org.khronos.webgl.Int32Array
import org.khronos.webgl.toByteArray
import org.khronos.webgl.toInt32Array
import org.khronos.webgl.toInt8Array
import org.khronos.webgl.toIntArray
import kotlin.js.ExperimentalJsExport

private object WasmBackend : HbBackend {
    override val versionString: String get() = hb_kmp_version_string() ?: ""

    override fun versionAtLeast(major: Int, minor: Int, micro: Int): Boolean =
        hb_kmp_version_atleast(major, minor, micro) != 0

    override fun tagFromString(value: String): Int = hb_kmp_tag_from_string(value)
    override fun tagToString(tag: Int): String = hb_kmp_tag_to_string(tag) ?: ""

    override fun languageFromString(value: String): Long = hb_kmp_language_from_string(value).toLong()
    override fun languageToString(language: Long): String = hb_kmp_language_to_string(language.toInt()) ?: ""

    override fun scriptFromString(value: String): Int = hb_kmp_script_from_string(value)
    override fun scriptToString(script: Int): String = hb_kmp_script_to_string(script) ?: ""

    override fun scriptHorizontalDirection(script: Int): Int =
        hb_kmp_script_get_horizontal_direction(script)

    override fun featureFromString(value: String): IntArray? =
        hb_kmp_feature_from_string(value)?.toIntArray()

    override fun featureToString(tag: Int, value: Int, start: Int, end: Int): String =
        hb_kmp_feature_to_string(tag, value, start, end) ?: ""

    override fun variationFromString(value: String): HbVariationData? {
        val data = hb_kmp_variation_from_string(value)?.toIntArray() ?: return null
        return HbVariationData(data[0], Float.fromBits(data[1]))
    }

    override fun variationToString(tag: Int, value: Float): String =
        hb_kmp_variation_to_string(tag, value) ?: ""

    override fun blobCreate(bytes: ByteArray): Long = hb_kmp_blob_create(bytes.toInt8Array()).toLong()
    override fun blobCreateFromFile(path: String): Long = hb_kmp_blob_create_from_file(path).toLong()
    override fun blobReference(blob: Long): Long = hb_kmp_blob_reference(blob.toInt()).toLong()
    override fun blobDestroy(blob: Long) = hb_kmp_blob_destroy(blob.toInt())
    override fun blobLength(blob: Long): Int = hb_kmp_blob_length(blob.toInt())
    override fun blobData(blob: Long): ByteArray = hb_kmp_blob_data(blob.toInt()).toByteArray()
    override fun blobSubBlob(blob: Long, offset: Int, length: Int): Long =
        hb_kmp_blob_sub_blob(blob.toInt(), offset, length).toLong()

    override fun faceCreate(blob: Long, index: Int): Long = hb_kmp_face_create(blob.toInt(), index).toLong()
    override fun faceCreateFromFile(path: String, index: Int): Long =
        hb_kmp_face_create_from_file(path, index).toLong()

    override fun faceReference(face: Long): Long = hb_kmp_face_reference(face.toInt()).toLong()
    override fun faceDestroy(face: Long) = hb_kmp_face_destroy(face.toInt())
    override fun faceUpem(face: Long): Int = hb_kmp_face_upem(face.toInt())
    override fun faceGlyphCount(face: Long): Int = hb_kmp_face_glyph_count(face.toInt())
    override fun faceIndex(face: Long): Int = hb_kmp_face_index(face.toInt())
    override fun faceTableTags(face: Long): IntArray = hb_kmp_face_table_tags(face.toInt()).toIntArray()
    override fun faceTableData(face: Long, tag: Int): ByteArray? =
        hb_kmp_face_table_data(face.toInt(), tag)?.toByteArray()

    override fun faceReferenceBlob(face: Long): Long = hb_kmp_face_reference_blob(face.toInt()).toLong()

    override fun fontCreate(face: Long): Long = hb_kmp_font_create(face.toInt()).toLong()
    override fun fontCreateSubFont(parent: Long): Long = hb_kmp_font_create_sub_font(parent.toInt()).toLong()
    override fun fontReference(font: Long): Long = hb_kmp_font_reference(font.toInt()).toLong()
    override fun fontDestroy(font: Long) = hb_kmp_font_destroy(font.toInt())
    override fun fontGetFace(font: Long): Long = hb_kmp_font_get_face(font.toInt()).toLong()
    override fun fontGetParent(font: Long): Long = hb_kmp_font_get_parent(font.toInt()).toLong()
    override fun fontSetParent(font: Long, parent: Long) = hb_kmp_font_set_parent(font.toInt(), parent.toInt())
    override fun fontSetScale(font: Long, xScale: Int, yScale: Int) =
        hb_kmp_font_set_scale(font.toInt(), xScale, yScale)

    override fun fontScaleX(font: Long): Int = hb_kmp_font_get_scale_x(font.toInt())
    override fun fontScaleY(font: Long): Int = hb_kmp_font_get_scale_y(font.toInt())
    override fun fontSetPpem(font: Long, xPpem: Int, yPpem: Int) =
        hb_kmp_font_set_ppem(font.toInt(), xPpem, yPpem)

    override fun fontPpemX(font: Long): Int = hb_kmp_font_get_ppem_x(font.toInt())
    override fun fontPpemY(font: Long): Int = hb_kmp_font_get_ppem_y(font.toInt())
    override fun fontSetVariations(font: Long, packed: IntArray) =
        hb_kmp_font_set_variations(font.toInt(), packed.toInt32Array())

    override fun fontSetVariation(font: Long, tag: Int, value: Float) =
        hb_kmp_font_set_variation(font.toInt(), tag, value)

    override fun fontGetGlyph(font: Long, unicode: Int, variationSelector: Int): Int =
        hb_kmp_font_get_glyph(font.toInt(), unicode, variationSelector)

    override fun fontGetNominalGlyph(font: Long, unicode: Int): Int =
        hb_kmp_font_get_nominal_glyph(font.toInt(), unicode)

    override fun fontGetVariationGlyph(font: Long, unicode: Int, variationSelector: Int): Int =
        hb_kmp_font_get_variation_glyph(font.toInt(), unicode, variationSelector)

    override fun fontGetGlyphName(font: Long, glyph: Int, maxLength: Int): String? =
        hb_kmp_font_get_glyph_name(font.toInt(), glyph, maxLength)

    override fun fontGetGlyphFromName(font: Long, name: String): Int =
        hb_kmp_font_get_glyph_from_name(font.toInt(), name)

    override fun fontGetGlyphHAdvance(font: Long, glyph: Int): Int =
        hb_kmp_font_get_glyph_h_advance(font.toInt(), glyph)

    override fun fontGetGlyphVAdvance(font: Long, glyph: Int): Int =
        hb_kmp_font_get_glyph_v_advance(font.toInt(), glyph)

    override fun fontGetGlyphExtents(font: Long, glyph: Int): IntArray? =
        hb_kmp_font_get_glyph_extents(font.toInt(), glyph)?.toIntArray()

    override fun fontGetExtents(font: Long): IntArray? = hb_kmp_font_get_extents(font.toInt())?.toIntArray()

    override fun fontGetGlyphContourPoint(font: Long, glyph: Int, pointIndex: Int): IntArray? =
        hb_kmp_font_get_glyph_contour_point(font.toInt(), glyph, pointIndex)?.toIntArray()

    override fun fontGetGlyphHOrigin(font: Long, glyph: Int): IntArray? =
        hb_kmp_font_get_glyph_h_origin(font.toInt(), glyph)?.toIntArray()

    override fun fontSetSyntheticBold(font: Long, x: Float, y: Float, inPlace: Boolean) =
        hb_kmp_font_set_synthetic_bold(font.toInt(), x, y, inPlace)

    override fun fontSetSyntheticSlant(font: Long, slant: Float) =
        hb_kmp_font_set_synthetic_slant(font.toInt(), slant)

    override fun bufferCreate(): Long = hb_kmp_buffer_create().toLong()
    override fun bufferReference(buffer: Long): Long = hb_kmp_buffer_reference(buffer.toInt()).toLong()
    override fun bufferDestroy(buffer: Long) = hb_kmp_buffer_destroy(buffer.toInt())
    override fun bufferReset(buffer: Long) = hb_kmp_buffer_reset(buffer.toInt())
    override fun bufferClearContents(buffer: Long) = hb_kmp_buffer_clear_contents(buffer.toInt())
    override fun bufferPreAllocate(buffer: Long, size: Int): Boolean =
        hb_kmp_buffer_pre_allocate(buffer.toInt(), size)

    override fun bufferLength(buffer: Long): Int = hb_kmp_buffer_get_length(buffer.toInt())
    override fun bufferHasPositions(buffer: Long): Boolean = hb_kmp_buffer_has_positions(buffer.toInt())

    override fun bufferAddUtf8(buffer: Long, text: ByteArray, offset: Int, length: Int) =
        hb_kmp_buffer_add_utf8(buffer.toInt(), text.toInt8Array(), text.size, offset, length)

    override fun bufferAddUtf16(buffer: Long, text: ShortArray, offset: Int, length: Int) {
        val values = IntArray(text.size) { text[it].toInt() }.toInt32Array()
        hb_kmp_buffer_add_utf16(buffer.toInt(), values, text.size, offset, length)
    }

    override fun bufferAddUtf32(buffer: Long, text: IntArray, offset: Int, length: Int) =
        hb_kmp_buffer_add_utf32(buffer.toInt(), text.toInt32Array(), text.size, offset, length)

    override fun bufferAddCodepoints(buffer: Long, text: IntArray, offset: Int, length: Int) =
        hb_kmp_buffer_add_codepoints(buffer.toInt(), text.toInt32Array(), text.size, offset, length)

    override fun bufferSetDirection(buffer: Long, direction: Int) = hb_kmp_buffer_set_direction(buffer.toInt(), direction)
    override fun bufferGetDirection(buffer: Long): Int = hb_kmp_buffer_get_direction(buffer.toInt())
    override fun bufferSetScript(buffer: Long, script: Int) = hb_kmp_buffer_set_script(buffer.toInt(), script)
    override fun bufferGetScript(buffer: Long): Int = hb_kmp_buffer_get_script(buffer.toInt())
    override fun bufferSetLanguage(buffer: Long, language: String) = hb_kmp_buffer_set_language(buffer.toInt(), language)
    override fun bufferGetLanguage(buffer: Long): String? = hb_kmp_buffer_get_language(buffer.toInt())
    override fun bufferSetClusterLevel(buffer: Long, level: Int) = hb_kmp_buffer_set_cluster_level(buffer.toInt(), level)
    override fun bufferGetClusterLevel(buffer: Long): Int = hb_kmp_buffer_get_cluster_level(buffer.toInt())
    override fun bufferSetFlags(buffer: Long, flags: Int) = hb_kmp_buffer_set_flags(buffer.toInt(), flags)
    override fun bufferGetFlags(buffer: Long): Int = hb_kmp_buffer_get_flags(buffer.toInt())
    override fun bufferSetContentType(buffer: Long, contentType: Int) =
        hb_kmp_buffer_set_content_type(buffer.toInt(), contentType)

    override fun bufferGetContentType(buffer: Long): Int = hb_kmp_buffer_get_content_type(buffer.toInt())
    override fun bufferSetReplacementCodepoint(buffer: Long, codepoint: Int) =
        hb_kmp_buffer_set_replacement_codepoint(buffer.toInt(), codepoint)

    override fun bufferGetReplacementCodepoint(buffer: Long): Int =
        hb_kmp_buffer_get_replacement_codepoint(buffer.toInt())

    override fun bufferGuessSegmentProperties(buffer: Long) =
        hb_kmp_buffer_guess_segment_properties(buffer.toInt())

    override fun bufferGlyphInfos(buffer: Long): IntArray = hb_kmp_buffer_glyph_infos(buffer.toInt()).toIntArray()
    override fun bufferGlyphPositions(buffer: Long): IntArray =
        hb_kmp_buffer_glyph_positions(buffer.toInt()).toIntArray()

    override fun bufferSerializeGlyphs(buffer: Long, font: Long, start: Int, end: Int, flags: Int): String? =
        hb_kmp_buffer_serialize_glyphs(buffer.toInt(), font.toInt(), start, end, flags)

    override fun shape(font: Long, buffer: Long, features: IntArray) =
        hb_kmp_shape(font.toInt(), buffer.toInt(), features.toInt32Array())

    override fun shapeFull(font: Long, buffer: Long, features: IntArray, shapers: Array<String>): Boolean =
        hb_kmp_shape_full(
            font.toInt(), buffer.toInt(), features.toInt32Array(),
            shapers.joinToString(",").ifEmpty { null },
        )

    override fun shapeListShapers(): Array<String> {
        val count = hb_kmp_shape_list_shapers_count()
        return Array(count) { index -> hb_kmp_shape_list_shapers_get(index) ?: "" }
    }

    override fun shapePlanCreate(
        face: Long,
        direction: Int,
        script: Int,
        language: String?,
        features: IntArray,
        shapers: Array<String>,
        cached: Boolean,
    ): Long {
        val shaperText = shapers.joinToString(",").ifEmpty { null }
        val featuresArray = features.toInt32Array()
        val handle = if (cached) {
            hb_kmp_shape_plan_create_cached(face.toInt(), direction, script, language, featuresArray, shaperText)
        } else {
            hb_kmp_shape_plan_create(face.toInt(), direction, script, language, featuresArray, shaperText)
        }
        return handle.toLong()
    }

    override fun shapePlanReference(plan: Long): Long = hb_kmp_shape_plan_reference(plan.toInt()).toLong()
    override fun shapePlanDestroy(plan: Long) = hb_kmp_shape_plan_destroy(plan.toInt())

    override fun shapePlanExecute(plan: Long, font: Long, buffer: Long, features: IntArray): Boolean =
        hb_kmp_shape_plan_execute(plan.toInt(), font.toInt(), buffer.toInt(), features.toInt32Array())

    override fun shapePlanGetShaper(plan: Long): String? = hb_kmp_shape_plan_get_shaper(plan.toInt())

    override fun setCreate(): Long = hb_kmp_set_create().toLong()
    override fun setReference(set: Long): Long = hb_kmp_set_reference(set.toInt()).toLong()
    override fun setDestroy(set: Long) = hb_kmp_set_destroy(set.toInt())
    override fun setClear(set: Long) = hb_kmp_set_clear(set.toInt())
    override fun setInvert(set: Long) = hb_kmp_set_invert(set.toInt())
    override fun setInverted(set: Long): Boolean = hb_kmp_set_is_inverted(set.toInt())
    override fun setAdd(set: Long, codepoint: Int) = hb_kmp_set_add(set.toInt(), codepoint)
    override fun setAddRange(set: Long, first: Int, last: Int) = hb_kmp_set_add_range(set.toInt(), first, last)
    override fun setAddSortedArray(set: Long, values: IntArray) =
        hb_kmp_set_add_sorted_array(set.toInt(), values.toInt32Array())

    override fun setHas(set: Long, codepoint: Int): Boolean = hb_kmp_set_has(set.toInt(), codepoint)
    override fun setDel(set: Long, codepoint: Int) = hb_kmp_set_del(set.toInt(), codepoint)
    override fun setDelRange(set: Long, first: Int, last: Int) = hb_kmp_set_del_range(set.toInt(), first, last)
    override fun setPopulation(set: Long): Int = hb_kmp_set_get_population(set.toInt())
    override fun setMin(set: Long): Int = hb_kmp_set_get_min(set.toInt())
    override fun setMax(set: Long): Int = hb_kmp_set_get_max(set.toInt())
    override fun setIsEmpty(set: Long): Boolean = hb_kmp_set_is_empty(set.toInt())
    override fun setNext(set: Long, codepoint: Int): Int = hb_kmp_set_next(set.toInt(), codepoint)
    override fun setUnion(set: Long, other: Long) = hb_kmp_set_union(set.toInt(), other.toInt())
    override fun setIntersect(set: Long, other: Long) = hb_kmp_set_intersect(set.toInt(), other.toInt())
    override fun setSubtract(set: Long, other: Long) = hb_kmp_set_subtract(set.toInt(), other.toInt())
    override fun setIterate(set: Long): IntArray = hb_kmp_set_iterate(set.toInt()).toIntArray()
    override fun setEquals(set: Long, other: Long): Boolean = hb_kmp_set_equals(set.toInt(), other.toInt())

    override fun mapCreate(): Long = hb_kmp_map_create().toLong()
    override fun mapReference(map: Long): Long = hb_kmp_map_reference(map.toInt()).toLong()
    override fun mapDestroy(map: Long) = hb_kmp_map_destroy(map.toInt())
    override fun mapClear(map: Long) = hb_kmp_map_clear(map.toInt())
    override fun mapSet(map: Long, key: Int, value: Int) = hb_kmp_map_set(map.toInt(), key, value)
    override fun mapGet(map: Long, key: Int): Int = hb_kmp_map_get(map.toInt(), key)
    override fun mapHas(map: Long, key: Int): Boolean = hb_kmp_map_has(map.toInt(), key)
    override fun mapDel(map: Long, key: Int) = hb_kmp_map_del(map.toInt(), key)
    override fun mapPopulation(map: Long): Int = hb_kmp_map_get_population(map.toInt())
    override fun mapIsEmpty(map: Long): Boolean = hb_kmp_map_is_empty(map.toInt())
    override fun mapEquals(map: Long, other: Long): Boolean = hb_kmp_map_equals(map.toInt(), other.toInt())
    override fun mapEntries(map: Long): IntArray = hb_kmp_map_entries(map.toInt()).toIntArray()

    override fun unicodeScript(codepoint: Int): Int = hb_kmp_unicode_script(codepoint)
    override fun unicodeGeneralCategory(codepoint: Int): Int = hb_kmp_unicode_general_category(codepoint)
    override fun unicodeCombiningClass(codepoint: Int): Int = hb_kmp_unicode_combining_class(codepoint)
    override fun unicodeMirroring(codepoint: Int): Int = hb_kmp_unicode_mirroring(codepoint)

    override fun unicodeCompose(a: Int, b: Int): Int? {
        val out = Int32Array(1)
        return if (hb_kmp_unicode_compose(a, b, out) == 0) null else out.toIntArray()[0]
    }

    override fun unicodeDecompose(ab: Int): IntArray? {
        val out = Int32Array(2)
        return if (hb_kmp_unicode_decompose(ab, out) == 0) null else out.toIntArray()
    }
    override fun call(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): Long =
        hb_kmp_call(op, a0.toInt(), a1.toInt(), a2.toInt(), a3.toInt(), a4.toInt()).toLong()

    override fun callBuffer(
        op: String,
        a0: Long,
        a1: Long,
        a2: Long,
        a3: Long,
        a4: Long,
        capacity: Int,
    ): ByteArray = hb_kmp_call_buffer(
        op, a0.toInt(), a1.toInt(), a2.toInt(), a3.toInt(), a4.toInt(), capacity,
    ).toByteArray()

    override fun callString(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): String? =
        hb_kmp_call_string(op, a0.toInt(), a1.toInt(), a2.toInt(), a3.toInt(), a4.toInt())
}


internal actual fun createHbBackend(): HbBackend = WasmBackend
