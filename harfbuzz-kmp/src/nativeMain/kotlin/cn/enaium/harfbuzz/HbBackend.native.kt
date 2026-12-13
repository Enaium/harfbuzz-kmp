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

@file:OptIn(ExperimentalForeignApi::class)

package cn.enaium.harfbuzz

import harfbuzz.hb_kmp_blob_create
import harfbuzz.hb_kmp_call
import harfbuzz.hb_kmp_call_buffer
import harfbuzz.hb_kmp_call_string
import harfbuzz.hb_kmp_blob_create_from_file
import harfbuzz.hb_kmp_blob_data
import harfbuzz.hb_kmp_blob_destroy
import harfbuzz.hb_kmp_blob_length
import harfbuzz.hb_kmp_blob_reference
import harfbuzz.hb_kmp_blob_sub_blob
import harfbuzz.hb_kmp_buffer_add_codepoints
import harfbuzz.hb_kmp_buffer_add_utf16
import harfbuzz.hb_kmp_buffer_add_utf32
import harfbuzz.hb_kmp_buffer_add_utf8
import harfbuzz.hb_kmp_buffer_clear_contents
import harfbuzz.hb_kmp_buffer_create
import harfbuzz.hb_kmp_buffer_destroy
import harfbuzz.hb_kmp_buffer_get_cluster_level
import harfbuzz.hb_kmp_buffer_get_content_type
import harfbuzz.hb_kmp_buffer_get_direction
import harfbuzz.hb_kmp_buffer_get_flags
import harfbuzz.hb_kmp_buffer_get_language
import harfbuzz.hb_kmp_buffer_get_length
import harfbuzz.hb_kmp_buffer_has_positions
import harfbuzz.hb_kmp_buffer_get_replacement_codepoint
import harfbuzz.hb_kmp_buffer_get_script
import harfbuzz.hb_kmp_buffer_guess_segment_properties
import harfbuzz.hb_kmp_buffer_glyph_infos
import harfbuzz.hb_kmp_buffer_glyph_positions
import harfbuzz.hb_kmp_buffer_pre_allocate
import harfbuzz.hb_kmp_buffer_reference
import harfbuzz.hb_kmp_buffer_reset
import harfbuzz.hb_kmp_buffer_serialize_glyphs
import harfbuzz.hb_kmp_buffer_set_cluster_level
import harfbuzz.hb_kmp_buffer_set_content_type
import harfbuzz.hb_kmp_buffer_set_direction
import harfbuzz.hb_kmp_buffer_set_flags
import harfbuzz.hb_kmp_buffer_set_language
import harfbuzz.hb_kmp_buffer_set_replacement_codepoint
import harfbuzz.hb_kmp_buffer_set_script
import harfbuzz.hb_kmp_face_create
import harfbuzz.hb_kmp_face_create_from_file
import harfbuzz.hb_kmp_face_destroy
import harfbuzz.hb_kmp_face_glyph_count
import harfbuzz.hb_kmp_face_index
import harfbuzz.hb_kmp_face_reference
import harfbuzz.hb_kmp_face_reference_blob
import harfbuzz.hb_kmp_face_table_data
import harfbuzz.hb_kmp_face_table_tags
import harfbuzz.hb_kmp_face_upem
import harfbuzz.hb_kmp_feature_from_string
import harfbuzz.hb_kmp_feature_to_string
import harfbuzz.hb_kmp_font_create
import harfbuzz.hb_kmp_font_create_sub_font
import harfbuzz.hb_kmp_font_destroy
import harfbuzz.hb_kmp_font_get_extents
import harfbuzz.hb_kmp_font_get_face
import harfbuzz.hb_kmp_font_get_glyph
import harfbuzz.hb_kmp_font_get_glyph_contour_point
import harfbuzz.hb_kmp_font_get_glyph_extents
import harfbuzz.hb_kmp_font_get_glyph_from_name
import harfbuzz.hb_kmp_font_get_glyph_h_advance
import harfbuzz.hb_kmp_font_get_glyph_h_origin
import harfbuzz.hb_kmp_font_get_glyph_name
import harfbuzz.hb_kmp_font_get_glyph_v_advance
import harfbuzz.hb_kmp_font_get_nominal_glyph
import harfbuzz.hb_kmp_font_get_parent
import harfbuzz.hb_kmp_font_get_ppem_x
import harfbuzz.hb_kmp_font_get_ppem_y
import harfbuzz.hb_kmp_font_get_scale_x
import harfbuzz.hb_kmp_font_get_scale_y
import harfbuzz.hb_kmp_font_get_variation_glyph
import harfbuzz.hb_kmp_font_reference
import harfbuzz.hb_kmp_font_set_parent
import harfbuzz.hb_kmp_font_set_ppem
import harfbuzz.hb_kmp_font_set_scale
import harfbuzz.hb_kmp_font_set_synthetic_bold
import harfbuzz.hb_kmp_font_set_synthetic_slant
import harfbuzz.hb_kmp_font_set_variation
import harfbuzz.hb_kmp_font_set_variations
import harfbuzz.hb_kmp_free_string
import harfbuzz.hb_kmp_language_from_string
import harfbuzz.hb_kmp_language_to_string
import harfbuzz.hb_kmp_map_clear
import harfbuzz.hb_kmp_map_create
import harfbuzz.hb_kmp_map_del
import harfbuzz.hb_kmp_map_destroy
import harfbuzz.hb_kmp_map_entries
import harfbuzz.hb_kmp_map_equals
import harfbuzz.hb_kmp_map_get
import harfbuzz.hb_kmp_map_get_population
import harfbuzz.hb_kmp_map_has
import harfbuzz.hb_kmp_map_is_empty
import harfbuzz.hb_kmp_map_reference
import harfbuzz.hb_kmp_map_set
import harfbuzz.hb_kmp_script_from_string
import harfbuzz.hb_kmp_script_get_horizontal_direction
import harfbuzz.hb_kmp_script_to_string
import harfbuzz.hb_kmp_set_add
import harfbuzz.hb_kmp_set_add_range
import harfbuzz.hb_kmp_set_add_sorted_array
import harfbuzz.hb_kmp_set_clear
import harfbuzz.hb_kmp_set_create
import harfbuzz.hb_kmp_set_del
import harfbuzz.hb_kmp_set_del_range
import harfbuzz.hb_kmp_set_destroy
import harfbuzz.hb_kmp_set_equals
import harfbuzz.hb_kmp_set_get_max
import harfbuzz.hb_kmp_set_get_min
import harfbuzz.hb_kmp_set_get_population
import harfbuzz.hb_kmp_set_has
import harfbuzz.hb_kmp_set_intersect
import harfbuzz.hb_kmp_set_invert
import harfbuzz.hb_kmp_set_is_empty
import harfbuzz.hb_kmp_set_is_inverted
import harfbuzz.hb_kmp_set_iterate
import harfbuzz.hb_kmp_set_next
import harfbuzz.hb_kmp_set_reference
import harfbuzz.hb_kmp_set_subtract
import harfbuzz.hb_kmp_set_union
import harfbuzz.hb_kmp_shape
import harfbuzz.hb_kmp_shape_full
import harfbuzz.hb_kmp_shape_list_shapers_count
import harfbuzz.hb_kmp_shape_list_shapers_get
import harfbuzz.hb_kmp_shape_plan_create
import harfbuzz.hb_kmp_shape_plan_create_cached
import harfbuzz.hb_kmp_shape_plan_destroy
import harfbuzz.hb_kmp_shape_plan_execute
import harfbuzz.hb_kmp_shape_plan_get_shaper
import harfbuzz.hb_kmp_shape_plan_reference
import harfbuzz.hb_kmp_tag_from_string
import harfbuzz.hb_kmp_tag_to_string
import harfbuzz.hb_kmp_unicode_combining_class
import harfbuzz.hb_kmp_unicode_compose
import harfbuzz.hb_kmp_unicode_decompose
import harfbuzz.hb_kmp_unicode_general_category
import harfbuzz.hb_kmp_unicode_mirroring
import harfbuzz.hb_kmp_unicode_script
import harfbuzz.hb_kmp_variation_from_string
import harfbuzz.hb_kmp_variation_to_string
import harfbuzz.hb_kmp_version_atleast
import harfbuzz.hb_kmp_version_string
import kotlinx.cinterop.COpaque
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.UShortVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.toCPointer
import kotlinx.cinterop.toLong
import kotlinx.cinterop.get
import kotlinx.cinterop.value
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned

private object NativeBackend : HbBackend {
    override val versionString: String get() = takeString(hb_kmp_version_string()) ?: ""

    override fun versionAtLeast(major: Int, minor: Int, micro: Int): Boolean =
        hb_kmp_version_atleast(major, minor, micro) != 0

    override fun tagFromString(value: String): Int = withCString(value) { hb_kmp_tag_from_string(it).toInt() }
    override fun tagToString(tag: Int): String = takeString(hb_kmp_tag_to_string(tag.toUInt())) ?: ""

    override fun languageFromString(value: String): Long =
        withCString(value) { hb_kmp_language_from_string(it).handle() }

    override fun languageToString(language: Long): String =
        takeString(hb_kmp_language_to_string(language.ptr())) ?: ""

    override fun scriptFromString(value: String): Int =
        withCString(value) { hb_kmp_script_from_string(it).toInt() }

    override fun scriptToString(script: Int): String =
        takeString(hb_kmp_script_to_string(script.toUInt())) ?: ""

    override fun scriptHorizontalDirection(script: Int): Int =
        hb_kmp_script_get_horizontal_direction(script.toUInt())

    override fun featureFromString(value: String): IntArray? = withCString(value) { text ->
        memScoped {
            val out = allocArray<IntVar>(4)
            if (hb_kmp_feature_from_string(text, out) == 0) null
            else IntArray(4) { out[it] }
        }
    }

    override fun featureToString(tag: Int, value: Int, start: Int, end: Int): String =
        takeString(hb_kmp_feature_to_string(tag.toUInt(), value.toUInt(), start.toUInt(), end.toUInt())) ?: ""

    override fun variationFromString(value: String): HbVariationData? = withCString(value) { text ->
        memScoped {
            val tag = alloc<UIntVar>()
            val variation = alloc<FloatVar>()
            if (hb_kmp_variation_from_string(text, tag.ptr, variation.ptr) == 0) null
            else HbVariationData(tag.value.toInt(), variation.value)
        }
    }

    override fun variationToString(tag: Int, value: Float): String =
        takeString(hb_kmp_variation_to_string(tag.toUInt(), value)) ?: ""

    override fun blobCreate(bytes: ByteArray): Long {
        if (bytes.isEmpty()) return hb_kmp_blob_create(null, 0).handle()
        return bytes.usePinned { hb_kmp_blob_create(it.addressOf(0).reinterpret(), bytes.size).handle() }
    }

    override fun blobCreateFromFile(path: String): Long =
        withCString(path) { hb_kmp_blob_create_from_file(it).handle() }

    override fun blobReference(blob: Long): Long = hb_kmp_blob_reference(blob.ptr()).handle()
    override fun blobDestroy(blob: Long) = hb_kmp_blob_destroy(blob.ptr())
    override fun blobLength(blob: Long): Int = hb_kmp_blob_length(blob.ptr())

    override fun blobData(blob: Long): ByteArray {
        val length = hb_kmp_blob_length(blob.ptr())
        if (length <= 0) return ByteArray(0)
        return ByteArray(length).also { out ->
            out.usePinned { hb_kmp_blob_data(blob.ptr(), it.addressOf(0).reinterpret(), length) }
        }
    }

    override fun blobSubBlob(blob: Long, offset: Int, length: Int): Long =
        hb_kmp_blob_sub_blob(blob.ptr(), offset.toUInt(), length.toUInt()).handle()

    override fun faceCreate(blob: Long, index: Int): Long = hb_kmp_face_create(blob.ptr(), index.toUInt()).handle()
    override fun faceCreateFromFile(path: String, index: Int): Long =
        withCString(path) { hb_kmp_face_create_from_file(it, index.toUInt()).handle() }

    override fun faceReference(face: Long): Long = hb_kmp_face_reference(face.ptr()).handle()
    override fun faceDestroy(face: Long) = hb_kmp_face_destroy(face.ptr())
    override fun faceUpem(face: Long): Int = hb_kmp_face_upem(face.ptr())
    override fun faceGlyphCount(face: Long): Int = hb_kmp_face_glyph_count(face.ptr())
    override fun faceIndex(face: Long): Int = hb_kmp_face_index(face.ptr())

    override fun faceTableTags(face: Long): IntArray {
        val count = hb_kmp_face_table_tags(face.ptr(), null, 0)
        if (count <= 0) return IntArray(0)
        return IntArray(count).also { tags ->
            tags.usePinned { hb_kmp_face_table_tags(face.ptr(), it.addressOf(0).reinterpret(), count) }
        }
    }

    override fun faceTableData(face: Long, tag: Int): ByteArray? {
        val length = hb_kmp_face_table_data(face.ptr(), tag.toUInt(), null, 0)
        if (length <= 0) return null
        return ByteArray(length).also { out ->
            out.usePinned { hb_kmp_face_table_data(face.ptr(), tag.toUInt(), it.addressOf(0).reinterpret(), length) }
        }
    }

    override fun faceReferenceBlob(face: Long): Long = hb_kmp_face_reference_blob(face.ptr()).handle()

    override fun fontCreate(face: Long): Long = hb_kmp_font_create(face.ptr()).handle()
    override fun fontCreateSubFont(parent: Long): Long = hb_kmp_font_create_sub_font(parent.ptr()).handle()
    override fun fontReference(font: Long): Long = hb_kmp_font_reference(font.ptr()).handle()
    override fun fontDestroy(font: Long) = hb_kmp_font_destroy(font.ptr())
    override fun fontGetFace(font: Long): Long = hb_kmp_font_get_face(font.ptr()).handle()
    override fun fontGetParent(font: Long): Long = hb_kmp_font_get_parent(font.ptr()).handle()
    override fun fontSetParent(font: Long, parent: Long) {
        hb_kmp_font_set_parent(font.ptr(), parent.ptr())
    }

    override fun fontSetScale(font: Long, xScale: Int, yScale: Int) =
        hb_kmp_font_set_scale(font.ptr(), xScale, yScale)

    override fun fontScaleX(font: Long): Int = hb_kmp_font_get_scale_x(font.ptr())
    override fun fontScaleY(font: Long): Int = hb_kmp_font_get_scale_y(font.ptr())
    override fun fontSetPpem(font: Long, xPpem: Int, yPpem: Int) =
        hb_kmp_font_set_ppem(font.ptr(), xPpem.toUInt(), yPpem.toUInt())

    override fun fontPpemX(font: Long): Int = hb_kmp_font_get_ppem_x(font.ptr())
    override fun fontPpemY(font: Long): Int = hb_kmp_font_get_ppem_y(font.ptr())

    override fun fontSetVariations(font: Long, packed: IntArray) {
        if (packed.isEmpty()) {
            hb_kmp_font_set_variations(font.ptr(), null, 0)
        } else {
            packed.usePinned { hb_kmp_font_set_variations(font.ptr(), it.addressOf(0), packed.size / 2) }
        }
    }

    override fun fontSetVariation(font: Long, tag: Int, value: Float) {
        hb_kmp_font_set_variation(font.ptr(), tag.toUInt(), value)
    }

    override fun fontGetGlyph(font: Long, unicode: Int, variationSelector: Int): Int =
        hb_kmp_font_get_glyph(font.ptr(), unicode.toUInt(), variationSelector.toUInt())

    override fun fontGetNominalGlyph(font: Long, unicode: Int): Int =
        hb_kmp_font_get_nominal_glyph(font.ptr(), unicode.toUInt())

    override fun fontGetVariationGlyph(font: Long, unicode: Int, variationSelector: Int): Int =
        hb_kmp_font_get_variation_glyph(font.ptr(), unicode.toUInt(), variationSelector.toUInt())

    override fun fontGetGlyphName(font: Long, glyph: Int, maxLength: Int): String? =
        takeString(hb_kmp_font_get_glyph_name(font.ptr(), glyph.toUInt(), maxLength.toUInt()))

    override fun fontGetGlyphFromName(font: Long, name: String): Int =
        withCString(name) { hb_kmp_font_get_glyph_from_name(font.ptr(), it) }

    override fun fontGetGlyphHAdvance(font: Long, glyph: Int): Int =
        hb_kmp_font_get_glyph_h_advance(font.ptr(), glyph.toUInt())

    override fun fontGetGlyphVAdvance(font: Long, glyph: Int): Int =
        hb_kmp_font_get_glyph_v_advance(font.ptr(), glyph.toUInt())

    override fun fontGetGlyphExtents(font: Long, glyph: Int): IntArray? = memScoped {
        val out = allocArray<IntVar>(4)
        if (hb_kmp_font_get_glyph_extents(font.ptr(), glyph.toUInt(), out) == 0) null
        else IntArray(4) { out[it] }
    }

    override fun fontGetExtents(font: Long): IntArray? = memScoped {
        val out = allocArray<IntVar>(3)
        if (hb_kmp_font_get_extents(font.ptr(), out) == 0) null else IntArray(3) { out[it] }
    }

    override fun fontGetGlyphContourPoint(font: Long, glyph: Int, pointIndex: Int): IntArray? = memScoped {
        val x = alloc<IntVar>()
        val y = alloc<IntVar>()
        if (hb_kmp_font_get_glyph_contour_point(font.ptr(), glyph.toUInt(), pointIndex.toUInt(), x.ptr, y.ptr) == 0) null
        else intArrayOf(x.value, y.value)
    }

    override fun fontGetGlyphHOrigin(font: Long, glyph: Int): IntArray? = memScoped {
        val x = alloc<IntVar>()
        val y = alloc<IntVar>()
        if (hb_kmp_font_get_glyph_h_origin(font.ptr(), glyph.toUInt(), x.ptr, y.ptr) == 0) null
        else intArrayOf(x.value, y.value)
    }

    override fun fontSetSyntheticBold(font: Long, x: Float, y: Float, inPlace: Boolean) =
        hb_kmp_font_set_synthetic_bold(font.ptr(), x, y, if (inPlace) 1 else 0)

    override fun fontSetSyntheticSlant(font: Long, slant: Float) =
        hb_kmp_font_set_synthetic_slant(font.ptr(), slant)

    override fun bufferCreate(): Long = hb_kmp_buffer_create().handle()
    override fun bufferReference(buffer: Long): Long = hb_kmp_buffer_reference(buffer.ptr()).handle()
    override fun bufferDestroy(buffer: Long) = hb_kmp_buffer_destroy(buffer.ptr())
    override fun bufferReset(buffer: Long) = hb_kmp_buffer_reset(buffer.ptr())
    override fun bufferClearContents(buffer: Long) = hb_kmp_buffer_clear_contents(buffer.ptr())
    override fun bufferPreAllocate(buffer: Long, size: Int): Boolean =
        hb_kmp_buffer_pre_allocate(buffer.ptr(), size) != 0

    override fun bufferLength(buffer: Long): Int = hb_kmp_buffer_get_length(buffer.ptr())
    override fun bufferHasPositions(buffer: Long): Boolean = hb_kmp_buffer_has_positions(buffer.ptr()) != 0

    override fun bufferAddUtf8(buffer: Long, text: ByteArray, offset: Int, length: Int) {
        if (text.isEmpty()) {
            hb_kmp_buffer_add_utf8(buffer.ptr(), null, 0, offset.toUInt(), length)
        } else {
            text.usePinned {
                hb_kmp_buffer_add_utf8(buffer.ptr(), it.addressOf(0).reinterpret(), text.size, offset.toUInt(), length)
            }
        }
    }

    override fun bufferAddUtf16(buffer: Long, text: ShortArray, offset: Int, length: Int) {
        if (text.isEmpty()) {
            hb_kmp_buffer_add_utf16(buffer.ptr(), null, 0, offset.toUInt(), length)
        } else {
            text.usePinned {
                hb_kmp_buffer_add_utf16(
                    buffer.ptr(), it.addressOf(0).reinterpret<UShortVar>(), text.size, offset.toUInt(), length,
                )
            }
        }
    }

    override fun bufferAddUtf32(buffer: Long, text: IntArray, offset: Int, length: Int) {
        if (text.isEmpty()) {
            hb_kmp_buffer_add_utf32(buffer.ptr(), null, 0, offset.toUInt(), length)
        } else {
            text.usePinned {
                hb_kmp_buffer_add_utf32(
                    buffer.ptr(), it.addressOf(0).reinterpret<UIntVar>(), text.size, offset.toUInt(), length,
                )
            }
        }
    }

    override fun bufferAddCodepoints(buffer: Long, text: IntArray, offset: Int, length: Int) {
        if (text.isEmpty()) {
            hb_kmp_buffer_add_codepoints(buffer.ptr(), null, 0, offset.toUInt(), length)
        } else {
            text.usePinned {
                hb_kmp_buffer_add_codepoints(
                    buffer.ptr(), it.addressOf(0).reinterpret<UIntVar>(), text.size, offset.toUInt(), length,
                )
            }
        }
    }

    override fun bufferSetDirection(buffer: Long, direction: Int) =
        hb_kmp_buffer_set_direction(buffer.ptr(), direction)

    override fun bufferGetDirection(buffer: Long): Int = hb_kmp_buffer_get_direction(buffer.ptr())
    override fun bufferSetScript(buffer: Long, script: Int) = hb_kmp_buffer_set_script(buffer.ptr(), script.toUInt())
    override fun bufferGetScript(buffer: Long): Int = hb_kmp_buffer_get_script(buffer.ptr()).toInt()

    override fun bufferSetLanguage(buffer: Long, language: String) =
        withCString(language) { hb_kmp_buffer_set_language(buffer.ptr(), it) }

    override fun bufferGetLanguage(buffer: Long): String? =
        takeString(hb_kmp_buffer_get_language(buffer.ptr()))

    override fun bufferSetClusterLevel(buffer: Long, level: Int) =
        hb_kmp_buffer_set_cluster_level(buffer.ptr(), level)

    override fun bufferGetClusterLevel(buffer: Long): Int = hb_kmp_buffer_get_cluster_level(buffer.ptr())
    override fun bufferSetFlags(buffer: Long, flags: Int) = hb_kmp_buffer_set_flags(buffer.ptr(), flags)
    override fun bufferGetFlags(buffer: Long): Int = hb_kmp_buffer_get_flags(buffer.ptr())
    override fun bufferSetContentType(buffer: Long, contentType: Int) =
        hb_kmp_buffer_set_content_type(buffer.ptr(), contentType)

    override fun bufferGetContentType(buffer: Long): Int = hb_kmp_buffer_get_content_type(buffer.ptr())
    override fun bufferSetReplacementCodepoint(buffer: Long, codepoint: Int) =
        hb_kmp_buffer_set_replacement_codepoint(buffer.ptr(), codepoint.toUInt())

    override fun bufferGetReplacementCodepoint(buffer: Long): Int =
        hb_kmp_buffer_get_replacement_codepoint(buffer.ptr()).toInt()

    override fun bufferGuessSegmentProperties(buffer: Long) = hb_kmp_buffer_guess_segment_properties(buffer.ptr())

    override fun bufferGlyphInfos(buffer: Long): IntArray {
        val count = hb_kmp_buffer_get_length(buffer.ptr())
        if (count <= 0) return IntArray(0)
        return IntArray(count * 6).also { out ->
            out.usePinned { hb_kmp_buffer_glyph_infos(buffer.ptr(), it.addressOf(0), count) }
        }
    }

    override fun bufferGlyphPositions(buffer: Long): IntArray {
        val count = hb_kmp_buffer_get_length(buffer.ptr())
        if (count <= 0) return IntArray(0)
        return IntArray(count * 5).also { out ->
            out.usePinned { hb_kmp_buffer_glyph_positions(buffer.ptr(), it.addressOf(0), count) }
        }
    }

    override fun bufferSerializeGlyphs(buffer: Long, font: Long, start: Int, end: Int, flags: Int): String? =
        takeString(hb_kmp_buffer_serialize_glyphs(buffer.ptr(), font.ptr(), start.toUInt(), end.toUInt(), flags))

    override fun shape(font: Long, buffer: Long, features: IntArray) {
        if (features.isEmpty()) {
            hb_kmp_shape(font.ptr(), buffer.ptr(), null, 0)
        } else {
            features.usePinned { hb_kmp_shape(font.ptr(), buffer.ptr(), it.addressOf(0), features.size / 4) }
        }
    }

    override fun shapeFull(font: Long, buffer: Long, features: IntArray, shapers: Array<String>): Boolean {
        val shaperText = shapers.joinToString(",")
        return withCString(shaperText.ifEmpty { null }) { shapersPtr ->
            if (features.isEmpty()) {
                hb_kmp_shape_full(font.ptr(), buffer.ptr(), null, 0, shapersPtr) != 0
            } else {
                features.usePinned {
                    hb_kmp_shape_full(font.ptr(), buffer.ptr(), it.addressOf(0), features.size / 4, shapersPtr) != 0
                }
            }
        }
    }

    override fun shapeListShapers(): Array<String> {
        val count = hb_kmp_shape_list_shapers_count()
        return Array(count) { index -> takeString(hb_kmp_shape_list_shapers_get(index)) ?: "" }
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
        return withCString(language) { languagePtr ->
            withCString(shaperText) { shapersPtr ->
                if (features.isEmpty()) {
                    (if (cached) {
                        hb_kmp_shape_plan_create_cached(face.ptr(), direction, script.toUInt(), languagePtr, null, 0, shapersPtr)
                    } else {
                        hb_kmp_shape_plan_create(face.ptr(), direction, script.toUInt(), languagePtr, null, 0, shapersPtr)
                    }).handle()
                } else {
                    features.usePinned { featuresPtr ->
                        (if (cached) {
                            hb_kmp_shape_plan_create_cached(
                                face.ptr(), direction, script.toUInt(), languagePtr,
                                featuresPtr.addressOf(0), features.size / 4, shapersPtr,
                            )
                        } else {
                            hb_kmp_shape_plan_create(
                                face.ptr(), direction, script.toUInt(), languagePtr,
                                featuresPtr.addressOf(0), features.size / 4, shapersPtr,
                            )
                        }).handle()
                    }
                }
            }
        }
    }

    override fun shapePlanReference(plan: Long): Long = hb_kmp_shape_plan_reference(plan.ptr()).handle()
    override fun shapePlanDestroy(plan: Long) = hb_kmp_shape_plan_destroy(plan.ptr())

    override fun shapePlanExecute(plan: Long, font: Long, buffer: Long, features: IntArray): Boolean {
        if (features.isEmpty()) return hb_kmp_shape_plan_execute(plan.ptr(), font.ptr(), buffer.ptr(), null, 0) != 0
        return features.usePinned {
            hb_kmp_shape_plan_execute(
                plan.ptr(), font.ptr(), buffer.ptr(), it.addressOf(0), features.size / 4,
            ) != 0
        }
    }

    override fun shapePlanGetShaper(plan: Long): String? = takeString(hb_kmp_shape_plan_get_shaper(plan.ptr()))

    override fun setCreate(): Long = hb_kmp_set_create().handle()
    override fun setReference(set: Long): Long = hb_kmp_set_reference(set.ptr()).handle()
    override fun setDestroy(set: Long) = hb_kmp_set_destroy(set.ptr())
    override fun setClear(set: Long) = hb_kmp_set_clear(set.ptr())
    override fun setInvert(set: Long) = hb_kmp_set_invert(set.ptr())
    override fun setInverted(set: Long): Boolean = hb_kmp_set_is_inverted(set.ptr()) != 0
    override fun setAdd(set: Long, codepoint: Int) = hb_kmp_set_add(set.ptr(), codepoint.toUInt())
    override fun setAddRange(set: Long, first: Int, last: Int) =
        hb_kmp_set_add_range(set.ptr(), first.toUInt(), last.toUInt())

    override fun setAddSortedArray(set: Long, values: IntArray) {
        if (values.isEmpty()) return
        values.usePinned { hb_kmp_set_add_sorted_array(set.ptr(), it.addressOf(0).reinterpret(), values.size) }
    }

    override fun setHas(set: Long, codepoint: Int): Boolean = hb_kmp_set_has(set.ptr(), codepoint.toUInt()) != 0
    override fun setDel(set: Long, codepoint: Int) = hb_kmp_set_del(set.ptr(), codepoint.toUInt())
    override fun setDelRange(set: Long, first: Int, last: Int) =
        hb_kmp_set_del_range(set.ptr(), first.toUInt(), last.toUInt())

    override fun setPopulation(set: Long): Int = hb_kmp_set_get_population(set.ptr())
    override fun setMin(set: Long): Int = hb_kmp_set_get_min(set.ptr()).toInt()
    override fun setMax(set: Long): Int = hb_kmp_set_get_max(set.ptr()).toInt()
    override fun setIsEmpty(set: Long): Boolean = hb_kmp_set_is_empty(set.ptr()) != 0

    override fun setNext(set: Long, codepoint: Int): Int = memScoped {
        val value = alloc<UIntVar>()
        value.value = codepoint.toUInt()
        if (hb_kmp_set_next(set.ptr(), value.ptr) == 0) -1 else value.value.toInt()
    }

    override fun setUnion(set: Long, other: Long) = hb_kmp_set_union(set.ptr(), other.ptr())
    override fun setIntersect(set: Long, other: Long) = hb_kmp_set_intersect(set.ptr(), other.ptr())
    override fun setSubtract(set: Long, other: Long) = hb_kmp_set_subtract(set.ptr(), other.ptr())

    override fun setIterate(set: Long): IntArray {
        val count = hb_kmp_set_get_population(set.ptr())
        if (count <= 0) return IntArray(0)
        return IntArray(count).also { out ->
            out.usePinned { hb_kmp_set_iterate(set.ptr(), it.addressOf(0).reinterpret(), count) }
        }
    }

    override fun setEquals(set: Long, other: Long): Boolean = hb_kmp_set_equals(set.ptr(), other.ptr()) != 0

    override fun mapCreate(): Long = hb_kmp_map_create().handle()
    override fun mapReference(map: Long): Long = hb_kmp_map_reference(map.ptr()).handle()
    override fun mapDestroy(map: Long) = hb_kmp_map_destroy(map.ptr())
    override fun mapClear(map: Long) = hb_kmp_map_clear(map.ptr())
    override fun mapSet(map: Long, key: Int, value: Int) =
        hb_kmp_map_set(map.ptr(), key.toUInt(), value.toUInt())

    override fun mapGet(map: Long, key: Int): Int = hb_kmp_map_get(map.ptr(), key.toUInt()).toInt()
    override fun mapHas(map: Long, key: Int): Boolean = hb_kmp_map_has(map.ptr(), key.toUInt()) != 0
    override fun mapDel(map: Long, key: Int) = hb_kmp_map_del(map.ptr(), key.toUInt())
    override fun mapPopulation(map: Long): Int = hb_kmp_map_get_population(map.ptr())
    override fun mapIsEmpty(map: Long): Boolean = hb_kmp_map_is_empty(map.ptr()) != 0
    override fun mapEquals(map: Long, other: Long): Boolean = hb_kmp_map_equals(map.ptr(), other.ptr()) != 0

    override fun mapEntries(map: Long): IntArray {
        val count = hb_kmp_map_get_population(map.ptr())
        if (count <= 0) return IntArray(0)
        return IntArray(count * 2).also { out ->
            out.usePinned { hb_kmp_map_entries(map.ptr(), it.addressOf(0).reinterpret(), count) }
        }
    }

    override fun unicodeScript(codepoint: Int): Int = hb_kmp_unicode_script(codepoint.toUInt()).toInt()
    override fun unicodeGeneralCategory(codepoint: Int): Int = hb_kmp_unicode_general_category(codepoint.toUInt())
    override fun unicodeCombiningClass(codepoint: Int): Int = hb_kmp_unicode_combining_class(codepoint.toUInt())
    override fun unicodeMirroring(codepoint: Int): Int = hb_kmp_unicode_mirroring(codepoint.toUInt()).toInt()

    override fun unicodeCompose(a: Int, b: Int): Int? = memScoped {
        val out = alloc<UIntVar>()
        if (hb_kmp_unicode_compose(a.toUInt(), b.toUInt(), out.ptr) == 0) null else out.value.toInt()
    }

    override fun unicodeDecompose(ab: Int): IntArray? = memScoped {
        val a = alloc<UIntVar>()
        val b = alloc<UIntVar>()
        if (hb_kmp_unicode_decompose(ab.toUInt(), a.ptr, b.ptr) == 0) null
        else intArrayOf(a.value.toInt(), b.value.toInt())
    }

    override fun call(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): Long =
        hb_kmp_call(op.cstr, a0.toULong(), a1.toULong(), a2.toULong(), a3.toULong(), a4.toULong()).toLong()

    override fun callBuffer(
        op: String,
        a0: Long,
        a1: Long,
        a2: Long,
        a3: Long,
        a4: Long,
        capacity: Int,
    ): ByteArray {
        var size = capacity.coerceAtLeast(64)
        while (true) {
            val out = ByteArray(size)
            val needed = out.usePinned {
                hb_kmp_call_buffer(
                    op.cstr,
                    a0.toULong(), a1.toULong(), a2.toULong(), a3.toULong(), a4.toULong(),
                    it.addressOf(0), size.toUInt(),
                ).toInt()
            }
            if (needed <= size) return out.copyOf(needed)
            size = needed
        }
    }

    override fun callString(op: String, a0: Long, a1: Long, a2: Long, a3: Long, a4: Long): String? =
        takeString(
            hb_kmp_call_string(
                op.cstr,
                a0.toULong(), a1.toULong(), a2.toULong(), a3.toULong(), a4.toULong(),
            ),
        )
}

private fun Long.ptr(): COpaquePointer? =
    if (this == 0L) null else toCPointer<COpaque>()

private fun COpaquePointer?.handle(): Long = this.toLong()

private inline fun <T> withCString(value: String?, block: (CPointer<ByteVar>?) -> T): T =
    memScoped { block(value?.cstr?.ptr) }

private fun takeString(value: CPointer<ByteVar>?): String? {
    if (value == null) return null
    val text = value.toKString()
    hb_kmp_free_string(value)
    return text
}

internal actual fun createHbBackend(): HbBackend = NativeBackend
