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
 * Flat, handle-based C API shared by the JNI and wasmJs backends.
 *
 * Handles are opaque object pointers. void* is pointer-sized everywhere:
 * jlong on the JVM, COpaquePointer in Kotlin/Native, and a 32-bit number in
 * WebAssembly. Strings returned by this API are heap-allocated
 * copies and must be released with hb_kmp_free_string(). Array outputs are
 * written into caller-provided buffers; the count/size is returned, and when
 * the buffer is too small only the prefix that fits is written.
 */

#ifndef HB_KMP_API_H
#define HB_KMP_API_H

#include <stdint.h>
#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef void *hb_kmp_handle_t;
typedef uint32_t hb_kmp_tag_t;

/*
 * Word width used by the generic op dispatcher. Handles are pointer-sized:
 * 64-bit on JVM/native, 32-bit in WebAssembly. Keeping the wasm ABI 32-bit
 * avoids BigInt marshalling in the JS glue.
 */
#ifdef __EMSCRIPTEN__
typedef uint32_t hb_kmp_word_t;
#else
typedef uint64_t hb_kmp_word_t;
#endif

/*
 * Generic extension dispatcher, used for API groups added after the original
 * handle-specific surface. `op` is a stable lowercase operation name; the
 * meaning of a0..a4 and the result is defined by AGENTS.md/API docs.
 */
hb_kmp_word_t hb_kmp_call(const char *op,
                          hb_kmp_word_t a0, hb_kmp_word_t a1,
                          hb_kmp_word_t a2, hb_kmp_word_t a3,
                          hb_kmp_word_t a4);
uint32_t hb_kmp_call_buffer(const char *op,
                            hb_kmp_word_t a0, hb_kmp_word_t a1,
                            hb_kmp_word_t a2, hb_kmp_word_t a3,
                            hb_kmp_word_t a4,
                            void *out, uint32_t capacity);
char *hb_kmp_call_string(const char *op,
                         hb_kmp_word_t a0, hb_kmp_word_t a1,
                         hb_kmp_word_t a2, hb_kmp_word_t a3,
                         hb_kmp_word_t a4);

/* ==================== library / common ==================== */

char *hb_kmp_version_string(void);
int hb_kmp_version_atleast(int major, int minor, int micro);
void hb_kmp_free_string(char *str);

hb_kmp_tag_t hb_kmp_tag_from_string(const char *str);
char *hb_kmp_tag_to_string(hb_kmp_tag_t tag);

hb_kmp_handle_t hb_kmp_language_from_string(const char *str);
char *hb_kmp_language_to_string(hb_kmp_handle_t language);
hb_kmp_tag_t hb_kmp_script_from_string(const char *str);
char *hb_kmp_script_to_string(hb_kmp_tag_t script);
int hb_kmp_script_get_horizontal_direction(hb_kmp_tag_t script);

int hb_kmp_feature_from_string(const char *str, int32_t *out /* 4 */);
char *hb_kmp_feature_to_string(hb_kmp_tag_t tag, uint32_t value, uint32_t start, uint32_t end);
int hb_kmp_variation_from_string(const char *str, uint32_t *tag, float *value);
char *hb_kmp_variation_to_string(uint32_t tag, float value);

/* ==================== blob ==================== */

hb_kmp_handle_t hb_kmp_blob_create(const uint8_t *data, int length);
hb_kmp_handle_t hb_kmp_blob_create_from_file(const char *path);
hb_kmp_handle_t hb_kmp_blob_reference(hb_kmp_handle_t blob);
void hb_kmp_blob_destroy(hb_kmp_handle_t blob);
int hb_kmp_blob_length(hb_kmp_handle_t blob);
int hb_kmp_blob_data(hb_kmp_handle_t blob, uint8_t *out, int capacity);
hb_kmp_handle_t hb_kmp_blob_sub_blob(hb_kmp_handle_t blob, uint32_t offset, uint32_t length);

/* ==================== face ==================== */

hb_kmp_handle_t hb_kmp_face_create(hb_kmp_handle_t blob, uint32_t index);
hb_kmp_handle_t hb_kmp_face_create_from_file(const char *path, uint32_t index);
hb_kmp_handle_t hb_kmp_face_reference(hb_kmp_handle_t face);
void hb_kmp_face_destroy(hb_kmp_handle_t face);
int hb_kmp_face_upem(hb_kmp_handle_t face);
int hb_kmp_face_glyph_count(hb_kmp_handle_t face);
int hb_kmp_face_index(hb_kmp_handle_t face);
int hb_kmp_face_table_tags(hb_kmp_handle_t face, hb_kmp_tag_t *out, int capacity);
int hb_kmp_face_table_data(hb_kmp_handle_t face, hb_kmp_tag_t tag, uint8_t *out, int capacity);
hb_kmp_handle_t hb_kmp_face_reference_blob(hb_kmp_handle_t face);

/* ==================== font ==================== */

hb_kmp_handle_t hb_kmp_font_create(hb_kmp_handle_t face);
hb_kmp_handle_t hb_kmp_font_create_sub_font(hb_kmp_handle_t parent);
hb_kmp_handle_t hb_kmp_font_reference(hb_kmp_handle_t font);
void hb_kmp_font_destroy(hb_kmp_handle_t font);
hb_kmp_handle_t hb_kmp_font_get_face(hb_kmp_handle_t font);
hb_kmp_handle_t hb_kmp_font_get_parent(hb_kmp_handle_t font);
int hb_kmp_font_set_parent(hb_kmp_handle_t font, hb_kmp_handle_t parent);

void hb_kmp_font_set_scale(hb_kmp_handle_t font, int x_scale, int y_scale);
int hb_kmp_font_get_scale_x(hb_kmp_handle_t font);
int hb_kmp_font_get_scale_y(hb_kmp_handle_t font);
void hb_kmp_font_set_ppem(hb_kmp_handle_t font, unsigned x_ppem, unsigned y_ppem);
int hb_kmp_font_get_ppem_x(hb_kmp_handle_t font);
int hb_kmp_font_get_ppem_y(hb_kmp_handle_t font);
int hb_kmp_font_set_variations(hb_kmp_handle_t font, const int32_t *packed, int count);
int hb_kmp_font_set_variation(hb_kmp_handle_t font, hb_kmp_tag_t tag, float value);

int hb_kmp_font_get_glyph(hb_kmp_handle_t font, uint32_t unicode, uint32_t variation_selector);
int hb_kmp_font_get_nominal_glyph(hb_kmp_handle_t font, uint32_t unicode);
int hb_kmp_font_get_variation_glyph(hb_kmp_handle_t font, uint32_t unicode, uint32_t variation_selector);
char *hb_kmp_font_get_glyph_name(hb_kmp_handle_t font, uint32_t glyph, unsigned max_length);
int hb_kmp_font_get_glyph_from_name(hb_kmp_handle_t font, const char *name);
int hb_kmp_font_get_glyph_h_advance(hb_kmp_handle_t font, uint32_t glyph);
int hb_kmp_font_get_glyph_v_advance(hb_kmp_handle_t font, uint32_t glyph);
int hb_kmp_font_get_glyph_extents(hb_kmp_handle_t font, uint32_t glyph, int32_t *out /* 4 */);
int hb_kmp_font_get_extents(hb_kmp_handle_t font, int32_t *out /* 3 */);
int hb_kmp_font_get_glyph_contour_point(hb_kmp_handle_t font, uint32_t glyph, unsigned point_index,
                                        int32_t *x, int32_t *y);
int hb_kmp_font_get_glyph_h_origin(hb_kmp_handle_t font, uint32_t glyph, int32_t *x, int32_t *y);
void hb_kmp_font_set_synthetic_bold(hb_kmp_handle_t font, float x, float y, int in_place);
void hb_kmp_font_set_synthetic_slant(hb_kmp_handle_t font, float slant);

/* ==================== buffer ==================== */

hb_kmp_handle_t hb_kmp_buffer_create(void);
hb_kmp_handle_t hb_kmp_buffer_reference(hb_kmp_handle_t buffer);
void hb_kmp_buffer_destroy(hb_kmp_handle_t buffer);
void hb_kmp_buffer_reset(hb_kmp_handle_t buffer);
void hb_kmp_buffer_clear_contents(hb_kmp_handle_t buffer);
int hb_kmp_buffer_pre_allocate(hb_kmp_handle_t buffer, int size);
int hb_kmp_buffer_get_length(hb_kmp_handle_t buffer);
int hb_kmp_buffer_has_positions(hb_kmp_handle_t buffer);

void hb_kmp_buffer_add_utf8(hb_kmp_handle_t buffer, const char *text, int text_length,
                            uint32_t item_offset, int item_length);
void hb_kmp_buffer_add_utf16(hb_kmp_handle_t buffer, const uint16_t *text, int text_length,
                             uint32_t item_offset, int item_length);
void hb_kmp_buffer_add_utf32(hb_kmp_handle_t buffer, const uint32_t *text, int text_length,
                             uint32_t item_offset, int item_length);
void hb_kmp_buffer_add_codepoints(hb_kmp_handle_t buffer, const uint32_t *text, int text_length,
                                  uint32_t item_offset, int item_length);

void hb_kmp_buffer_set_direction(hb_kmp_handle_t buffer, int direction);
int hb_kmp_buffer_get_direction(hb_kmp_handle_t buffer);
void hb_kmp_buffer_set_script(hb_kmp_handle_t buffer, hb_kmp_tag_t script);
hb_kmp_tag_t hb_kmp_buffer_get_script(hb_kmp_handle_t buffer);
void hb_kmp_buffer_set_language(hb_kmp_handle_t buffer, const char *language);
char *hb_kmp_buffer_get_language(hb_kmp_handle_t buffer);
void hb_kmp_buffer_set_cluster_level(hb_kmp_handle_t buffer, int level);
int hb_kmp_buffer_get_cluster_level(hb_kmp_handle_t buffer);
void hb_kmp_buffer_set_flags(hb_kmp_handle_t buffer, int flags);
int hb_kmp_buffer_get_flags(hb_kmp_handle_t buffer);
void hb_kmp_buffer_set_content_type(hb_kmp_handle_t buffer, int content_type);
int hb_kmp_buffer_get_content_type(hb_kmp_handle_t buffer);
void hb_kmp_buffer_set_replacement_codepoint(hb_kmp_handle_t buffer, uint32_t replacement);
uint32_t hb_kmp_buffer_get_replacement_codepoint(hb_kmp_handle_t buffer);
void hb_kmp_buffer_guess_segment_properties(hb_kmp_handle_t buffer);

/*
 * Writes 6 int32 per glyph: codepoint, cluster, mask, glyph flags, var1, var2.
 * Returns the glyph count.
 */
int hb_kmp_buffer_glyph_infos(hb_kmp_handle_t buffer, int32_t *out, int capacity);
/* Writes 5 int32 per glyph: x_advance, y_advance, x_offset, y_offset, var. */
int hb_kmp_buffer_glyph_positions(hb_kmp_handle_t buffer, int32_t *out, int capacity);
char *hb_kmp_buffer_serialize_glyphs(hb_kmp_handle_t buffer, hb_kmp_handle_t font,
                                     uint32_t start, uint32_t end, int flags);

/* ==================== shaping ==================== */

void hb_kmp_shape(hb_kmp_handle_t font, hb_kmp_handle_t buffer,
                  const int32_t *features, int feature_count);
/* shapers is a comma-separated list ("ot,graphite2"); NULL/empty means all. */
int hb_kmp_shape_full(hb_kmp_handle_t font, hb_kmp_handle_t buffer,
                      const int32_t *features, int feature_count,
                      const char *shapers);

int hb_kmp_shape_list_shapers_count(void);
char *hb_kmp_shape_list_shapers_get(int index);

hb_kmp_handle_t hb_kmp_shape_plan_create(hb_kmp_handle_t face, int direction, hb_kmp_tag_t script,
                                         const char *language,
                                         const int32_t *features, int feature_count,
                                         const char *shapers);
hb_kmp_handle_t hb_kmp_shape_plan_create_cached(hb_kmp_handle_t face, int direction, hb_kmp_tag_t script,
                                                const char *language,
                                                const int32_t *features, int feature_count,
                                                const char *shapers);
hb_kmp_handle_t hb_kmp_shape_plan_reference(hb_kmp_handle_t plan);
void hb_kmp_shape_plan_destroy(hb_kmp_handle_t plan);
int hb_kmp_shape_plan_execute(hb_kmp_handle_t plan, hb_kmp_handle_t font, hb_kmp_handle_t buffer,
                              const int32_t *features, int feature_count);
char *hb_kmp_shape_plan_get_shaper(hb_kmp_handle_t plan);

/* ==================== set ==================== */

hb_kmp_handle_t hb_kmp_set_create(void);
hb_kmp_handle_t hb_kmp_set_reference(hb_kmp_handle_t set);
void hb_kmp_set_destroy(hb_kmp_handle_t set);
void hb_kmp_set_clear(hb_kmp_handle_t set);
void hb_kmp_set_invert(hb_kmp_handle_t set);
int hb_kmp_set_is_inverted(hb_kmp_handle_t set);
void hb_kmp_set_add(hb_kmp_handle_t set, uint32_t codepoint);
void hb_kmp_set_add_range(hb_kmp_handle_t set, uint32_t first, uint32_t last);
void hb_kmp_set_add_sorted_array(hb_kmp_handle_t set, const uint32_t *values, int count);
int hb_kmp_set_has(hb_kmp_handle_t set, uint32_t codepoint);
void hb_kmp_set_del(hb_kmp_handle_t set, uint32_t codepoint);
void hb_kmp_set_del_range(hb_kmp_handle_t set, uint32_t first, uint32_t last);
int hb_kmp_set_get_population(hb_kmp_handle_t set);
uint32_t hb_kmp_set_get_min(hb_kmp_handle_t set);
uint32_t hb_kmp_set_get_max(hb_kmp_handle_t set);
int hb_kmp_set_is_empty(hb_kmp_handle_t set);
int hb_kmp_set_next(hb_kmp_handle_t set, uint32_t *codepoint);
void hb_kmp_set_union(hb_kmp_handle_t set, hb_kmp_handle_t other);
void hb_kmp_set_intersect(hb_kmp_handle_t set, hb_kmp_handle_t other);
void hb_kmp_set_subtract(hb_kmp_handle_t set, hb_kmp_handle_t other);
int hb_kmp_set_iterate(hb_kmp_handle_t set, uint32_t *out, int capacity);
int hb_kmp_set_equals(hb_kmp_handle_t set, hb_kmp_handle_t other);

/* ==================== map ==================== */

hb_kmp_handle_t hb_kmp_map_create(void);
hb_kmp_handle_t hb_kmp_map_reference(hb_kmp_handle_t map);
void hb_kmp_map_destroy(hb_kmp_handle_t map);
void hb_kmp_map_clear(hb_kmp_handle_t map);
void hb_kmp_map_set(hb_kmp_handle_t map, uint32_t key, uint32_t value);
uint32_t hb_kmp_map_get(hb_kmp_handle_t map, uint32_t key);
int hb_kmp_map_has(hb_kmp_handle_t map, uint32_t key);
void hb_kmp_map_del(hb_kmp_handle_t map, uint32_t key);
int hb_kmp_map_get_population(hb_kmp_handle_t map);
int hb_kmp_map_is_empty(hb_kmp_handle_t map);
int hb_kmp_map_equals(hb_kmp_handle_t map, hb_kmp_handle_t other);
/* Writes pairs (key, value) and returns the pair count. */
int hb_kmp_map_entries(hb_kmp_handle_t map, uint32_t *out, int capacity);

/* ==================== unicode ==================== */

hb_kmp_tag_t hb_kmp_unicode_script(uint32_t codepoint);
int hb_kmp_unicode_general_category(uint32_t codepoint);
int hb_kmp_unicode_combining_class(uint32_t codepoint);
uint32_t hb_kmp_unicode_mirroring(uint32_t codepoint);
int hb_kmp_unicode_compose(uint32_t a, uint32_t b, uint32_t *ab);
int hb_kmp_unicode_decompose(uint32_t ab, uint32_t *a, uint32_t *b);

#ifdef __cplusplus
}
#endif

#endif /* HB_KMP_API_H */
