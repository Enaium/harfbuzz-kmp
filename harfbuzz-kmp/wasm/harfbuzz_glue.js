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

/*
 * Glue between the Emscripten-compiled HarfBuzz module (harfbuzz_wasm.js) and
 * Kotlin/Wasm. Instantiates the module and exposes every hb_kmp_* shim function
 * as a global that Kotlin's external declarations can call.
 *
 * Marshaling conventions:
 *   - handles and scalars are JS numbers;
 *   - strings are converted with UTF8ToString/stringToUTF8 and freed;
 *   - byte/int arrays are copied into the heap for the call and freed;
 *   - array results are copied out and returned as typed arrays.
 */

export async function initHarfBuzz(options = {}) {
    const mod = await import('./harfbuzz_wasm.js');
    const loadHarfBuzz = typeof mod.default === 'function' ? mod.default : mod;
    const Module = await loadHarfBuzz(options);

    const malloc = Module._malloc;
    const free = Module._free;

    const allocStr = (s) => {
        if (s === null || s === undefined) return 0;
        const bytes = Module.lengthBytesUTF8(s) + 1;
        const p = malloc(bytes);
        Module.stringToUTF8(s, p >>> 0, bytes);
        return p;
    };
    const readAndFree = (p) => {
        if (!p) return null;
        const s = Module.UTF8ToString(p >>> 0);
        free(p >>> 0);
        return s;
    };
    const allocBytes = (array) => {
        const p = malloc(Math.max(array.length, 1));
        Module.HEAPU8.set(array, p >>> 0);
        return p;
    };
    const allocI32 = (array) => {
        const p = malloc(Math.max(array.length, 1) * 4);
        Module.HEAP32.set(array, (p >>> 0) >>> 2);
        return p;
    };
    const copyI32 = (p, count) => {
        const address = p >>> 0;
        return Module.HEAP32.slice(address >>> 2, (address >>> 2) + count);
    };
    const copyU8 = (p, count) => {
        const address = p >>> 0;
        return Module.HEAPU8.slice(address, address + count);
    };
    const readInt32Array = (p, count) => {
        const result = copyI32(p, count);
        free(p >>> 0);
        return result;
    };
    const readUint8Array = (p, count) => {
        const result = copyU8(p, count);
        free(p >>> 0);
        return new Int8Array(result.buffer, result.byteOffset, result.length);
    };

    globalThis.hb_kmp_version_string = () => {
        const result = Module._hb_kmp_version_string();
        return readAndFree(result);
    };

    globalThis.hb_kmp_version_atleast = (a0, a1, a2) => {
        const result = Module._hb_kmp_version_atleast(a0, a1, a2) !== 0;
        return result;
    };

    globalThis.hb_kmp_tag_from_string = (a0) => {
        const s0 = allocStr(a0);
        const result = Module._hb_kmp_tag_from_string(s0);
        free(s0 >>> 0);
        return result;
    };

    globalThis.hb_kmp_tag_to_string = (a0) => {
        const result = Module._hb_kmp_tag_to_string(a0);
        return readAndFree(result);
    };

    globalThis.hb_kmp_language_from_string = (a0) => {
        const s0 = allocStr(a0);
        const result = Module._hb_kmp_language_from_string(s0);
        free(s0 >>> 0);
        return result;
    };

    globalThis.hb_kmp_language_to_string = (a0) => {
        const result = Module._hb_kmp_language_to_string(a0);
        return readAndFree(result);
    };

    globalThis.hb_kmp_script_from_string = (a0) => {
        const s0 = allocStr(a0);
        const result = Module._hb_kmp_script_from_string(s0);
        free(s0 >>> 0);
        return result;
    };

    globalThis.hb_kmp_script_to_string = (a0) => {
        const result = Module._hb_kmp_script_to_string(a0);
        return readAndFree(result);
    };

    globalThis.hb_kmp_script_get_horizontal_direction = (a0) => {
        const result = Module._hb_kmp_script_get_horizontal_direction(a0);
        return result;
    };

    globalThis.hb_kmp_feature_to_string = (a0, a1, a2, a3) => {
        const result = Module._hb_kmp_feature_to_string(a0, a1, a2, a3);
        return readAndFree(result);
    };

    globalThis.hb_kmp_variation_to_string = (a0, a1) => {
        const result = Module._hb_kmp_variation_to_string(a0, a1);
        return readAndFree(result);
    };

    globalThis.hb_kmp_blob_create_from_file = (a0) => {
        const s0 = allocStr(a0);
        const result = Module._hb_kmp_blob_create_from_file(s0);
        free(s0 >>> 0);
        return result;
    };

    globalThis.hb_kmp_blob_reference = (a0) => {
        const result = Module._hb_kmp_blob_reference(a0);
        return result;
    };

    globalThis.hb_kmp_blob_destroy = (a0) => {
        Module._hb_kmp_blob_destroy(a0);
    };

    globalThis.hb_kmp_blob_length = (a0) => {
        const result = Module._hb_kmp_blob_length(a0);
        return result;
    };

    globalThis.hb_kmp_blob_sub_blob = (a0, a1, a2) => {
        const result = Module._hb_kmp_blob_sub_blob(a0, a1, a2);
        return result;
    };

    globalThis.hb_kmp_face_create = (a0, a1) => {
        const result = Module._hb_kmp_face_create(a0, a1);
        return result;
    };

    globalThis.hb_kmp_face_create_from_file = (a0, a1) => {
        const s0 = allocStr(a0);
        const result = Module._hb_kmp_face_create_from_file(s0, a1);
        free(s0 >>> 0);
        return result;
    };

    globalThis.hb_kmp_face_reference = (a0) => {
        const result = Module._hb_kmp_face_reference(a0);
        return result;
    };

    globalThis.hb_kmp_face_destroy = (a0) => {
        Module._hb_kmp_face_destroy(a0);
    };

    globalThis.hb_kmp_face_upem = (a0) => {
        const result = Module._hb_kmp_face_upem(a0);
        return result;
    };

    globalThis.hb_kmp_face_glyph_count = (a0) => {
        const result = Module._hb_kmp_face_glyph_count(a0);
        return result;
    };

    globalThis.hb_kmp_face_index = (a0) => {
        const result = Module._hb_kmp_face_index(a0);
        return result;
    };

    globalThis.hb_kmp_face_reference_blob = (a0) => {
        const result = Module._hb_kmp_face_reference_blob(a0);
        return result;
    };

    globalThis.hb_kmp_font_create = (a0) => {
        const result = Module._hb_kmp_font_create(a0);
        return result;
    };

    globalThis.hb_kmp_font_create_sub_font = (a0) => {
        const result = Module._hb_kmp_font_create_sub_font(a0);
        return result;
    };

    globalThis.hb_kmp_font_reference = (a0) => {
        const result = Module._hb_kmp_font_reference(a0);
        return result;
    };

    globalThis.hb_kmp_font_destroy = (a0) => {
        Module._hb_kmp_font_destroy(a0);
    };

    globalThis.hb_kmp_font_get_face = (a0) => {
        const result = Module._hb_kmp_font_get_face(a0);
        return result;
    };

    globalThis.hb_kmp_font_get_parent = (a0) => {
        const result = Module._hb_kmp_font_get_parent(a0);
        return result;
    };

    globalThis.hb_kmp_font_set_parent = (a0, a1) => {
        Module._hb_kmp_font_set_parent(a0, a1);
    };

    globalThis.hb_kmp_font_set_scale = (a0, a1, a2) => {
        Module._hb_kmp_font_set_scale(a0, a1, a2);
    };

    globalThis.hb_kmp_font_get_scale_x = (a0) => {
        const result = Module._hb_kmp_font_get_scale_x(a0);
        return result;
    };

    globalThis.hb_kmp_font_get_scale_y = (a0) => {
        const result = Module._hb_kmp_font_get_scale_y(a0);
        return result;
    };

    globalThis.hb_kmp_font_set_ppem = (a0, a1, a2) => {
        Module._hb_kmp_font_set_ppem(a0, a1, a2);
    };

    globalThis.hb_kmp_font_get_ppem_x = (a0) => {
        const result = Module._hb_kmp_font_get_ppem_x(a0);
        return result;
    };

    globalThis.hb_kmp_font_get_ppem_y = (a0) => {
        const result = Module._hb_kmp_font_get_ppem_y(a0);
        return result;
    };

    globalThis.hb_kmp_font_set_variation = (a0, a1, a2) => {
        Module._hb_kmp_font_set_variation(a0, a1, a2);
    };

    globalThis.hb_kmp_font_get_glyph = (a0, a1, a2) => {
        const result = Module._hb_kmp_font_get_glyph(a0, a1, a2);
        return result;
    };

    globalThis.hb_kmp_font_get_nominal_glyph = (a0, a1) => {
        const result = Module._hb_kmp_font_get_nominal_glyph(a0, a1);
        return result;
    };

    globalThis.hb_kmp_font_get_variation_glyph = (a0, a1, a2) => {
        const result = Module._hb_kmp_font_get_variation_glyph(a0, a1, a2);
        return result;
    };

    globalThis.hb_kmp_font_get_glyph_name = (a0, a1, a2) => {
        const result = Module._hb_kmp_font_get_glyph_name(a0, a1, a2);
        return readAndFree(result);
    };

    globalThis.hb_kmp_font_get_glyph_from_name = (a0, a1) => {
        const s1 = allocStr(a1);
        const result = Module._hb_kmp_font_get_glyph_from_name(a0, s1);
        free(s1 >>> 0);
        return result;
    };

    globalThis.hb_kmp_font_get_glyph_h_advance = (a0, a1) => {
        const result = Module._hb_kmp_font_get_glyph_h_advance(a0, a1);
        return result;
    };

    globalThis.hb_kmp_font_get_glyph_v_advance = (a0, a1) => {
        const result = Module._hb_kmp_font_get_glyph_v_advance(a0, a1);
        return result;
    };

    globalThis.hb_kmp_font_get_glyph_contour_point = (a0, a1, a2) => {
        const result = Module._hb_kmp_font_get_glyph_contour_point(a0, a1, a2);
    };

    globalThis.hb_kmp_font_get_glyph_h_origin = (a0, a1) => {
        const result = Module._hb_kmp_font_get_glyph_h_origin(a0, a1);
    };

    globalThis.hb_kmp_font_set_synthetic_bold = (a0, a1, a2, a3) => {
        Module._hb_kmp_font_set_synthetic_bold(a0, a1, a2, a3 ? 1 : 0);
    };

    globalThis.hb_kmp_font_set_synthetic_slant = (a0, a1) => {
        Module._hb_kmp_font_set_synthetic_slant(a0, a1);
    };

    globalThis.hb_kmp_buffer_create = () => {
        const result = Module._hb_kmp_buffer_create();
        return result;
    };

    globalThis.hb_kmp_buffer_reference = (a0) => {
        const result = Module._hb_kmp_buffer_reference(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_destroy = (a0) => {
        Module._hb_kmp_buffer_destroy(a0);
    };

    globalThis.hb_kmp_buffer_reset = (a0) => {
        Module._hb_kmp_buffer_reset(a0);
    };

    globalThis.hb_kmp_buffer_clear_contents = (a0) => {
        Module._hb_kmp_buffer_clear_contents(a0);
    };

    globalThis.hb_kmp_buffer_pre_allocate = (a0, a1) => {
        const result = Module._hb_kmp_buffer_pre_allocate(a0, a1) !== 0;
        return result;
    };

    globalThis.hb_kmp_buffer_has_positions = (a0) => {
        const result = Module._hb_kmp_buffer_has_positions(a0) !== 0;
        return result;
    };

    globalThis.hb_kmp_buffer_get_length = (a0) => {
        const result = Module._hb_kmp_buffer_get_length(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_add_utf8 = (a0, a1, a2, a3, a4) => {
        const b1 = allocBytes(a1);
        Module._hb_kmp_buffer_add_utf8(a0, b1, a2, a3, a4);
        free(b1 >>> 0);
    };

    globalThis.hb_kmp_buffer_add_utf32 = (a0, a1, a2, a3, a4) => {
        const v1 = allocI32(a1);
        Module._hb_kmp_buffer_add_utf32(a0, v1, a2, a3, a4);
        free(v1 >>> 0);
    };

    globalThis.hb_kmp_buffer_add_codepoints = (a0, a1, a2, a3, a4) => {
        const v1 = allocI32(a1);
        Module._hb_kmp_buffer_add_codepoints(a0, v1, a2, a3, a4);
        free(v1 >>> 0);
    };

    globalThis.hb_kmp_buffer_set_direction = (a0, a1) => {
        Module._hb_kmp_buffer_set_direction(a0, a1);
    };

    globalThis.hb_kmp_buffer_get_direction = (a0) => {
        const result = Module._hb_kmp_buffer_get_direction(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_set_script = (a0, a1) => {
        Module._hb_kmp_buffer_set_script(a0, a1);
    };

    globalThis.hb_kmp_buffer_get_script = (a0) => {
        const result = Module._hb_kmp_buffer_get_script(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_set_language = (a0, a1) => {
        const s1 = allocStr(a1);
        Module._hb_kmp_buffer_set_language(a0, s1);
        free(s1 >>> 0);
    };

    globalThis.hb_kmp_buffer_get_language = (a0) => {
        const result = Module._hb_kmp_buffer_get_language(a0);
        return readAndFree(result);
    };

    globalThis.hb_kmp_buffer_set_cluster_level = (a0, a1) => {
        Module._hb_kmp_buffer_set_cluster_level(a0, a1);
    };

    globalThis.hb_kmp_buffer_get_cluster_level = (a0) => {
        const result = Module._hb_kmp_buffer_get_cluster_level(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_set_flags = (a0, a1) => {
        Module._hb_kmp_buffer_set_flags(a0, a1);
    };

    globalThis.hb_kmp_buffer_get_flags = (a0) => {
        const result = Module._hb_kmp_buffer_get_flags(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_set_content_type = (a0, a1) => {
        Module._hb_kmp_buffer_set_content_type(a0, a1);
    };

    globalThis.hb_kmp_buffer_get_content_type = (a0) => {
        const result = Module._hb_kmp_buffer_get_content_type(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_set_replacement_codepoint = (a0, a1) => {
        Module._hb_kmp_buffer_set_replacement_codepoint(a0, a1);
    };

    globalThis.hb_kmp_buffer_get_replacement_codepoint = (a0) => {
        const result = Module._hb_kmp_buffer_get_replacement_codepoint(a0);
        return result;
    };

    globalThis.hb_kmp_buffer_guess_segment_properties = (a0) => {
        Module._hb_kmp_buffer_guess_segment_properties(a0);
    };

    globalThis.hb_kmp_buffer_serialize_glyphs = (a0, a1, a2, a3, a4) => {
        const result = Module._hb_kmp_buffer_serialize_glyphs(a0, a1, a2, a3, a4);
        return readAndFree(result);
    };

    globalThis.hb_kmp_shape_list_shapers_count = () => {
        const result = Module._hb_kmp_shape_list_shapers_count();
        return result;
    };

    globalThis.hb_kmp_shape_list_shapers_get = (a0) => {
        const result = Module._hb_kmp_shape_list_shapers_get(a0);
        return readAndFree(result);
    };

    globalThis.hb_kmp_shape_plan_reference = (a0) => {
        const result = Module._hb_kmp_shape_plan_reference(a0);
        return result;
    };

    globalThis.hb_kmp_shape_plan_destroy = (a0) => {
        Module._hb_kmp_shape_plan_destroy(a0);
    };

    globalThis.hb_kmp_shape_plan_get_shaper = (a0) => {
        const result = Module._hb_kmp_shape_plan_get_shaper(a0);
        return readAndFree(result);
    };

    globalThis.hb_kmp_set_create = () => {
        const result = Module._hb_kmp_set_create();
        return result;
    };

    globalThis.hb_kmp_set_reference = (a0) => {
        const result = Module._hb_kmp_set_reference(a0);
        return result;
    };

    globalThis.hb_kmp_set_destroy = (a0) => {
        Module._hb_kmp_set_destroy(a0);
    };

    globalThis.hb_kmp_set_clear = (a0) => {
        Module._hb_kmp_set_clear(a0);
    };

    globalThis.hb_kmp_set_invert = (a0) => {
        Module._hb_kmp_set_invert(a0);
    };

    globalThis.hb_kmp_set_is_inverted = (a0) => {
        const result = Module._hb_kmp_set_is_inverted(a0) !== 0;
        return result;
    };

    globalThis.hb_kmp_set_add = (a0, a1) => {
        Module._hb_kmp_set_add(a0, a1);
    };

    globalThis.hb_kmp_set_add_range = (a0, a1, a2) => {
        Module._hb_kmp_set_add_range(a0, a1, a2);
    };

    globalThis.hb_kmp_set_has = (a0, a1) => {
        const result = Module._hb_kmp_set_has(a0, a1) !== 0;
        return result;
    };

    globalThis.hb_kmp_set_del = (a0, a1) => {
        Module._hb_kmp_set_del(a0, a1);
    };

    globalThis.hb_kmp_set_del_range = (a0, a1, a2) => {
        Module._hb_kmp_set_del_range(a0, a1, a2);
    };

    globalThis.hb_kmp_set_get_population = (a0) => {
        const result = Module._hb_kmp_set_get_population(a0);
        return result;
    };

    globalThis.hb_kmp_set_get_min = (a0) => {
        const result = Module._hb_kmp_set_get_min(a0);
        return result;
    };

    globalThis.hb_kmp_set_get_max = (a0) => {
        const result = Module._hb_kmp_set_get_max(a0);
        return result;
    };

    globalThis.hb_kmp_set_is_empty = (a0) => {
        const result = Module._hb_kmp_set_is_empty(a0) !== 0;
        return result;
    };

    globalThis.hb_kmp_set_union = (a0, a1) => {
        Module._hb_kmp_set_union(a0, a1);
    };

    globalThis.hb_kmp_set_intersect = (a0, a1) => {
        Module._hb_kmp_set_intersect(a0, a1);
    };

    globalThis.hb_kmp_set_subtract = (a0, a1) => {
        Module._hb_kmp_set_subtract(a0, a1);
    };

    globalThis.hb_kmp_set_equals = (a0, a1) => {
        const result = Module._hb_kmp_set_equals(a0, a1) !== 0;
        return result;
    };

    globalThis.hb_kmp_map_create = () => {
        const result = Module._hb_kmp_map_create();
        return result;
    };

    globalThis.hb_kmp_map_reference = (a0) => {
        const result = Module._hb_kmp_map_reference(a0);
        return result;
    };

    globalThis.hb_kmp_map_destroy = (a0) => {
        Module._hb_kmp_map_destroy(a0);
    };

    globalThis.hb_kmp_map_clear = (a0) => {
        Module._hb_kmp_map_clear(a0);
    };

    globalThis.hb_kmp_map_set = (a0, a1, a2) => {
        Module._hb_kmp_map_set(a0, a1, a2);
    };

    globalThis.hb_kmp_map_get = (a0, a1) => {
        const result = Module._hb_kmp_map_get(a0, a1);
        return result;
    };

    globalThis.hb_kmp_map_has = (a0, a1) => {
        const result = Module._hb_kmp_map_has(a0, a1) !== 0;
        return result;
    };

    globalThis.hb_kmp_map_del = (a0, a1) => {
        Module._hb_kmp_map_del(a0, a1);
    };

    globalThis.hb_kmp_map_get_population = (a0) => {
        const result = Module._hb_kmp_map_get_population(a0);
        return result;
    };

    globalThis.hb_kmp_map_is_empty = (a0) => {
        const result = Module._hb_kmp_map_is_empty(a0) !== 0;
        return result;
    };

    globalThis.hb_kmp_map_equals = (a0, a1) => {
        const result = Module._hb_kmp_map_equals(a0, a1) !== 0;
        return result;
    };

    globalThis.hb_kmp_unicode_script = (a0) => {
        const result = Module._hb_kmp_unicode_script(a0);
        return result;
    };

    globalThis.hb_kmp_unicode_general_category = (a0) => {
        const result = Module._hb_kmp_unicode_general_category(a0);
        return result;
    };

    globalThis.hb_kmp_unicode_combining_class = (a0) => {
        const result = Module._hb_kmp_unicode_combining_class(a0);
        return result;
    };

    globalThis.hb_kmp_unicode_mirroring = (a0) => {
        const result = Module._hb_kmp_unicode_mirroring(a0);
        return result;
    };


    globalThis.hb_kmp_feature_from_string = (value) => {
        const text = allocStr(value);
        const p = malloc(16);
        const ok = Module._hb_kmp_feature_from_string(text, p);
        free(text >>> 0);
        if (!ok) { free(p >>> 0); return null; }
        return readInt32Array(p, 4);
    };

    globalThis.hb_kmp_variation_from_string = (value) => {
        const text = allocStr(value);
        const p = malloc(8);
        const ok = Module._hb_kmp_variation_from_string(text, p, p + 4);
        free(text >>> 0);
        if (!ok) { free(p >>> 0); return null; }
        return readInt32Array(p, 2);
    };

    globalThis.hb_kmp_blob_create = (data) => {
        const p = allocBytes(data);
        const result = Module._hb_kmp_blob_create(p, data.length);
        free(p >>> 0);
        return result;
    };

    globalThis.hb_kmp_blob_data = (blob) => {
        const length = Module._hb_kmp_blob_length(blob);
        if (length <= 0) return new Int8Array(0);
        const p = malloc(length);
        Module._hb_kmp_blob_data(blob, p, length);
        return readUint8Array(p, length);
    };

    globalThis.hb_kmp_face_table_tags = (face) => {
        const count = Module._hb_kmp_face_table_tags(face, 0, 0);
        if (count <= 0) return new Int32Array(0);
        const p = malloc(count * 4);
        Module._hb_kmp_face_table_tags(face, p, count);
        return readInt32Array(p, count);
    };

    globalThis.hb_kmp_face_table_data = (face, tag) => {
        const length = Module._hb_kmp_face_table_data(face, tag, 0, 0);
        if (length <= 0) return null;
        const p = malloc(length);
        Module._hb_kmp_face_table_data(face, tag, p, length);
        return readUint8Array(p, length);
    };

    globalThis.hb_kmp_font_get_glyph_extents = (font, glyph) => {
        const p = malloc(16);
        const ok = Module._hb_kmp_font_get_glyph_extents(font, glyph, p);
        if (!ok) { free(p >>> 0); return null; }
        return readInt32Array(p, 4);
    };

    globalThis.hb_kmp_font_get_extents = (font) => {
        const p = malloc(12);
        const ok = Module._hb_kmp_font_get_extents(font, p);
        if (!ok) { free(p >>> 0); return null; }
        return readInt32Array(p, 3);
    };

    globalThis.hb_kmp_buffer_add_utf16 = (buffer, text, textLength, offset, length) => {
        const p = malloc(Math.max(textLength, 1) * 2);
        const address = p >>> 0;
        for (let i = 0; i < textLength; i++) Module.HEAPU16[(address >>> 1) + i] = text[i] & 0xFFFF;
        Module._hb_kmp_buffer_add_utf16(buffer, p, textLength, offset, length);
        free(p >>> 0);
    };

    globalThis.hb_kmp_buffer_glyph_infos = (buffer) => {
        const count = Module._hb_kmp_buffer_get_length(buffer);
        if (count <= 0) return new Int32Array(0);
        const p = malloc(count * 6 * 4);
        Module._hb_kmp_buffer_glyph_infos(buffer, p, count);
        return readInt32Array(p, count * 6);
    };

    globalThis.hb_kmp_buffer_glyph_positions = (buffer) => {
        const count = Module._hb_kmp_buffer_get_length(buffer);
        if (count <= 0) return new Int32Array(0);
        const p = malloc(count * 5 * 4);
        Module._hb_kmp_buffer_glyph_positions(buffer, p, count);
        return readInt32Array(p, count * 5);
    };

    globalThis.hb_kmp_set_iterate = (set) => {
        const count = Module._hb_kmp_set_get_population(set);
        if (count <= 0) return new Int32Array(0);
        const p = malloc(count * 4);
        Module._hb_kmp_set_iterate(set, p, count);
        return readInt32Array(p, count);
    };

    globalThis.hb_kmp_map_entries = (map) => {
        const count = Module._hb_kmp_map_get_population(map);
        if (count <= 0) return new Int32Array(0);
        const p = malloc(count * 2 * 4);
        Module._hb_kmp_map_entries(map, p, count);
        return readInt32Array(p, count * 2);
    };

    globalThis.hb_kmp_unicode_compose = (a, b, out) => {
        const p = malloc(4);
        const ok = Module._hb_kmp_unicode_compose(a, b, p);
        if (ok) out[0] = Module.HEAP32[(p >>> 0) >>> 2];
        free(p >>> 0);
        return ok;
    };

    globalThis.hb_kmp_unicode_decompose = (ab, out) => {
        const p = malloc(8);
        const ok = Module._hb_kmp_unicode_decompose(ab, p, p + 4);
        if (ok) {
            out[0] = Module.HEAP32[(p >>> 0) >>> 2];
            out[1] = Module.HEAP32[((p >>> 0) >>> 2) + 1];
        }
        free(p >>> 0);
        return ok;
    };


    globalThis.hb_kmp_font_set_variations = (font, packed) => {
        const p = allocI32(packed);
        Module._hb_kmp_font_set_variations(font, p, packed.length / 2);
        free(p >>> 0);
    };

    globalThis.hb_kmp_set_add_sorted_array = (set, values) => {
        const p = allocI32(values);
        Module._hb_kmp_set_add_sorted_array(set, p, values.length);
        free(p >>> 0);
    };

    globalThis.hb_kmp_shape = (font, buffer, features) => {
        const p = allocI32(features);
        Module._hb_kmp_shape(font, buffer, p, features.length / 4);
        free(p >>> 0);
    };

    globalThis.hb_kmp_shape_full = (font, buffer, features, shapers) => {
        const p = allocI32(features);
        const s = allocStr(shapers);
        const result = Module._hb_kmp_shape_full(font, buffer, p, features.length / 4, s) !== 0;
        free(p >>> 0);
        free(s >>> 0);
        return result;
    };

    globalThis.hb_kmp_shape_plan_create = (face, direction, script, language, features, shapers) => {
        const lang = allocStr(language);
        const p = allocI32(features);
        const s = allocStr(shapers);
        const result = Module._hb_kmp_shape_plan_create(face, direction, script, lang, p, features.length / 4, s);
        free(lang >>> 0);
        free(p >>> 0);
        free(s >>> 0);
        return result;
    };

    globalThis.hb_kmp_shape_plan_create_cached = (face, direction, script, language, features, shapers) => {
        const lang = allocStr(language);
        const p = allocI32(features);
        const s = allocStr(shapers);
        const result = Module._hb_kmp_shape_plan_create_cached(face, direction, script, lang, p, features.length / 4, s);
        free(lang >>> 0);
        free(p >>> 0);
        free(s >>> 0);
        return result;
    };

    globalThis.hb_kmp_shape_plan_execute = (plan, font, buffer, features) => {
        const p = allocI32(features);
        const result = Module._hb_kmp_shape_plan_execute(plan, font, buffer, p, features.length / 4) !== 0;
        free(p >>> 0);
        return result;
    };


    globalThis.hb_kmp_set_next = (set, codepoint) => {
        const p = malloc(4);
        Module.HEAP32[(p >>> 0) >>> 2] = codepoint;
        const ok = Module._hb_kmp_set_next(set, p);
        const result = ok ? Module.HEAP32[(p >>> 0) >>> 2] : -1;
        free(p >>> 0);
        return result;
    };


    globalThis.hb_kmp_call = (op, a0, a1, a2, a3, a4) => {
        const s = allocStr(op);
        const result = Module._hb_kmp_call(s, a0 >>> 0, a1 >>> 0, a2 >>> 0, a3 >>> 0, a4 >>> 0);
        free(s >>> 0);
        return result;
    };

    globalThis.hb_kmp_call_buffer = (op, a0, a1, a2, a3, a4, capacity) => {
        const s = allocStr(op);
        let cap = capacity >>> 0;
        if (!cap) cap = 64;
        let p = malloc(cap);
        let needed = Module._hb_kmp_call_buffer(
            s, a0 >>> 0, a1 >>> 0, a2 >>> 0, a3 >>> 0, a4 >>> 0, p, cap,
        );
        if (needed > cap) {
            free(p >>> 0);
            cap = needed;
            p = malloc(cap);
            needed = Module._hb_kmp_call_buffer(
                s, a0 >>> 0, a1 >>> 0, a2 >>> 0, a3 >>> 0, a4 >>> 0, p, cap,
            );
        }
        const out = copyU8(p, needed);
        free(p >>> 0);
        free(s >>> 0);
        return out;
    };

    globalThis.hb_kmp_call_string = (op, a0, a1, a2, a3, a4) => {
        const s = allocStr(op);
        const result = Module._hb_kmp_call_string(
            s, a0 >>> 0, a1 >>> 0, a2 >>> 0, a3 >>> 0, a4 >>> 0,
        );
        free(s >>> 0);
        return readAndFree(result);
    };

    return Module;
}
