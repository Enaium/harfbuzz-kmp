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
import org.khronos.webgl.Int8Array
import kotlin.js.ExperimentalJsExport

/*
 * Declarations for the JS glue (harfbuzz_glue.js) that wraps the
 * Emscripten-compiled HarfBuzz module. The glue is loaded and initialized by
 * the host page before the Kotlin/Wasm module runs.
 *
 * Handles are 32-bit wasm pointers. Strings and byte arrays are marshaled by
 * the glue; array-returning functions return typed arrays that the Kotlin side
 * copies immediately.
 */

internal external fun hb_kmp_version_string(): String?
internal external fun hb_kmp_version_atleast(major: Int, minor: Int, micro: Int): Int
internal external fun hb_kmp_tag_from_string(value: String): Int
internal external fun hb_kmp_tag_to_string(tag: Int): String?
internal external fun hb_kmp_language_from_string(value: String): Int
internal external fun hb_kmp_language_to_string(language: Int): String?
internal external fun hb_kmp_script_from_string(value: String): Int
internal external fun hb_kmp_script_to_string(script: Int): String?
internal external fun hb_kmp_script_get_horizontal_direction(script: Int): Int
internal external fun hb_kmp_feature_from_string(value: String): Int32Array?
internal external fun hb_kmp_feature_to_string(tag: Int, value: Int, start: Int, end: Int): String?
internal external fun hb_kmp_variation_from_string(value: String): Int32Array?
internal external fun hb_kmp_variation_to_string(tag: Int, value: Float): String?

internal external fun hb_kmp_blob_create(data: Int8Array): Int
internal external fun hb_kmp_blob_create_from_file(path: String): Int
internal external fun hb_kmp_blob_reference(blob: Int): Int
internal external fun hb_kmp_blob_destroy(blob: Int)
internal external fun hb_kmp_blob_length(blob: Int): Int
internal external fun hb_kmp_blob_data(blob: Int): Int8Array
internal external fun hb_kmp_blob_sub_blob(blob: Int, offset: Int, length: Int): Int

internal external fun hb_kmp_face_create(blob: Int, index: Int): Int
internal external fun hb_kmp_face_create_from_file(path: String, index: Int): Int
internal external fun hb_kmp_face_reference(face: Int): Int
internal external fun hb_kmp_face_destroy(face: Int)
internal external fun hb_kmp_face_upem(face: Int): Int
internal external fun hb_kmp_face_glyph_count(face: Int): Int
internal external fun hb_kmp_face_index(face: Int): Int
internal external fun hb_kmp_face_table_tags(face: Int): Int32Array
internal external fun hb_kmp_face_table_data(face: Int, tag: Int): Int8Array?
internal external fun hb_kmp_face_reference_blob(face: Int): Int

internal external fun hb_kmp_font_create(face: Int): Int
internal external fun hb_kmp_font_create_sub_font(parent: Int): Int
internal external fun hb_kmp_font_reference(font: Int): Int
internal external fun hb_kmp_font_destroy(font: Int)
internal external fun hb_kmp_font_get_face(font: Int): Int
internal external fun hb_kmp_font_get_parent(font: Int): Int
internal external fun hb_kmp_font_set_parent(font: Int, parent: Int)
internal external fun hb_kmp_font_set_scale(font: Int, xScale: Int, yScale: Int)
internal external fun hb_kmp_font_get_scale_x(font: Int): Int
internal external fun hb_kmp_font_get_scale_y(font: Int): Int
internal external fun hb_kmp_font_set_ppem(font: Int, xPpem: Int, yPpem: Int)
internal external fun hb_kmp_font_get_ppem_x(font: Int): Int
internal external fun hb_kmp_font_get_ppem_y(font: Int): Int
internal external fun hb_kmp_font_set_variations(font: Int, packed: Int32Array)
internal external fun hb_kmp_font_set_variation(font: Int, tag: Int, value: Float)
internal external fun hb_kmp_font_get_glyph(font: Int, unicode: Int, variationSelector: Int): Int
internal external fun hb_kmp_font_get_nominal_glyph(font: Int, unicode: Int): Int
internal external fun hb_kmp_font_get_variation_glyph(font: Int, unicode: Int, variationSelector: Int): Int
internal external fun hb_kmp_font_get_glyph_name(font: Int, glyph: Int, maxLength: Int): String?
internal external fun hb_kmp_font_get_glyph_from_name(font: Int, name: String): Int
internal external fun hb_kmp_font_get_glyph_h_advance(font: Int, glyph: Int): Int
internal external fun hb_kmp_font_get_glyph_v_advance(font: Int, glyph: Int): Int
internal external fun hb_kmp_font_get_glyph_extents(font: Int, glyph: Int): Int32Array?
internal external fun hb_kmp_font_get_extents(font: Int): Int32Array?
internal external fun hb_kmp_font_get_glyph_contour_point(font: Int, glyph: Int, pointIndex: Int): Int32Array?
internal external fun hb_kmp_font_get_glyph_h_origin(font: Int, glyph: Int): Int32Array?
internal external fun hb_kmp_font_set_synthetic_bold(font: Int, x: Float, y: Float, inPlace: Boolean)
internal external fun hb_kmp_font_set_synthetic_slant(font: Int, slant: Float)

internal external fun hb_kmp_buffer_create(): Int
internal external fun hb_kmp_buffer_reference(buffer: Int): Int
internal external fun hb_kmp_buffer_destroy(buffer: Int)
internal external fun hb_kmp_buffer_reset(buffer: Int)
internal external fun hb_kmp_buffer_clear_contents(buffer: Int)
internal external fun hb_kmp_buffer_pre_allocate(buffer: Int, size: Int): Boolean
internal external fun hb_kmp_buffer_get_length(buffer: Int): Int
internal external fun hb_kmp_buffer_has_positions(buffer: Int): Boolean
internal external fun hb_kmp_buffer_add_utf8(buffer: Int, text: Int8Array, textLength: Int, offset: Int, length: Int)
internal external fun hb_kmp_buffer_add_utf16(buffer: Int, text: Int32Array, textLength: Int, offset: Int, length: Int)
internal external fun hb_kmp_buffer_add_utf32(buffer: Int, text: Int32Array, textLength: Int, offset: Int, length: Int)
internal external fun hb_kmp_buffer_add_codepoints(buffer: Int, text: Int32Array, textLength: Int, offset: Int, length: Int)
internal external fun hb_kmp_buffer_set_direction(buffer: Int, direction: Int)
internal external fun hb_kmp_buffer_get_direction(buffer: Int): Int
internal external fun hb_kmp_buffer_set_script(buffer: Int, script: Int)
internal external fun hb_kmp_buffer_get_script(buffer: Int): Int
internal external fun hb_kmp_buffer_set_language(buffer: Int, language: String)
internal external fun hb_kmp_buffer_get_language(buffer: Int): String?
internal external fun hb_kmp_buffer_set_cluster_level(buffer: Int, level: Int)
internal external fun hb_kmp_buffer_get_cluster_level(buffer: Int): Int
internal external fun hb_kmp_buffer_set_flags(buffer: Int, flags: Int)
internal external fun hb_kmp_buffer_get_flags(buffer: Int): Int
internal external fun hb_kmp_buffer_set_content_type(buffer: Int, contentType: Int)
internal external fun hb_kmp_buffer_get_content_type(buffer: Int): Int
internal external fun hb_kmp_buffer_set_replacement_codepoint(buffer: Int, codepoint: Int)
internal external fun hb_kmp_buffer_get_replacement_codepoint(buffer: Int): Int
internal external fun hb_kmp_buffer_guess_segment_properties(buffer: Int)
internal external fun hb_kmp_buffer_glyph_infos(buffer: Int): Int32Array
internal external fun hb_kmp_buffer_glyph_positions(buffer: Int): Int32Array
internal external fun hb_kmp_buffer_serialize_glyphs(buffer: Int, font: Int, start: Int, end: Int, flags: Int): String?

internal external fun hb_kmp_shape(font: Int, buffer: Int, features: Int32Array)
internal external fun hb_kmp_shape_full(font: Int, buffer: Int, features: Int32Array, shapers: String?): Boolean
internal external fun hb_kmp_shape_list_shapers_count(): Int
internal external fun hb_kmp_shape_list_shapers_get(index: Int): String?
internal external fun hb_kmp_shape_plan_create(
    face: Int,
    direction: Int,
    script: Int,
    language: String?,
    features: Int32Array,
    shapers: String?,
): Int

internal external fun hb_kmp_shape_plan_create_cached(
    face: Int,
    direction: Int,
    script: Int,
    language: String?,
    features: Int32Array,
    shapers: String?,
): Int

internal external fun hb_kmp_shape_plan_reference(plan: Int): Int
internal external fun hb_kmp_shape_plan_destroy(plan: Int)
internal external fun hb_kmp_shape_plan_execute(plan: Int, font: Int, buffer: Int, features: Int32Array): Boolean
internal external fun hb_kmp_shape_plan_get_shaper(plan: Int): String?

internal external fun hb_kmp_set_create(): Int
internal external fun hb_kmp_set_reference(set: Int): Int
internal external fun hb_kmp_set_destroy(set: Int)
internal external fun hb_kmp_set_clear(set: Int)
internal external fun hb_kmp_set_invert(set: Int)
internal external fun hb_kmp_set_is_inverted(set: Int): Boolean
internal external fun hb_kmp_set_add(set: Int, codepoint: Int)
internal external fun hb_kmp_set_add_range(set: Int, first: Int, last: Int)
internal external fun hb_kmp_set_add_sorted_array(set: Int, values: Int32Array)
internal external fun hb_kmp_set_has(set: Int, codepoint: Int): Boolean
internal external fun hb_kmp_set_del(set: Int, codepoint: Int)
internal external fun hb_kmp_set_del_range(set: Int, first: Int, last: Int)
internal external fun hb_kmp_set_get_population(set: Int): Int
internal external fun hb_kmp_set_get_min(set: Int): Int
internal external fun hb_kmp_set_get_max(set: Int): Int
internal external fun hb_kmp_set_is_empty(set: Int): Boolean
internal external fun hb_kmp_set_next(set: Int, codepoint: Int): Int
internal external fun hb_kmp_set_union(set: Int, other: Int)
internal external fun hb_kmp_set_intersect(set: Int, other: Int)
internal external fun hb_kmp_set_subtract(set: Int, other: Int)
internal external fun hb_kmp_set_iterate(set: Int): Int32Array
internal external fun hb_kmp_set_equals(set: Int, other: Int): Boolean

internal external fun hb_kmp_map_create(): Int
internal external fun hb_kmp_map_reference(map: Int): Int
internal external fun hb_kmp_map_destroy(map: Int)
internal external fun hb_kmp_map_clear(map: Int)
internal external fun hb_kmp_map_set(map: Int, key: Int, value: Int)
internal external fun hb_kmp_map_get(map: Int, key: Int): Int
internal external fun hb_kmp_map_has(map: Int, key: Int): Boolean
internal external fun hb_kmp_map_del(map: Int, key: Int)
internal external fun hb_kmp_map_get_population(map: Int): Int
internal external fun hb_kmp_map_is_empty(map: Int): Boolean
internal external fun hb_kmp_map_equals(map: Int, other: Int): Boolean
internal external fun hb_kmp_map_entries(map: Int): Int32Array

internal external fun hb_kmp_unicode_script(codepoint: Int): Int
internal external fun hb_kmp_unicode_general_category(codepoint: Int): Int
internal external fun hb_kmp_unicode_combining_class(codepoint: Int): Int
internal external fun hb_kmp_unicode_mirroring(codepoint: Int): Int
internal external fun hb_kmp_unicode_compose(a: Int, b: Int, out: Int32Array): Int
internal external fun hb_kmp_unicode_decompose(ab: Int, out: Int32Array): Int
internal external fun hb_kmp_call(op: String, a0: Int, a1: Int, a2: Int, a3: Int, a4: Int): Int
internal external fun hb_kmp_call_buffer(op: String, a0: Int, a1: Int, a2: Int, a3: Int, a4: Int, capacity: Int): Int8Array
internal external fun hb_kmp_call_string(op: String, a0: Int, a1: Int, a2: Int, a3: Int, a4: Int): String?
