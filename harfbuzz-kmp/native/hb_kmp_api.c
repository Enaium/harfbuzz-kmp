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

#include "hb_kmp_api.h"

#include <hb.h>

#include <stdlib.h>
#include <string.h>

static char *hb_kmp_strdup(const char *s)
{
    if (!s) return NULL;
    size_t n = strlen(s);
    char *copy = (char *) malloc(n + 1);
    if (!copy) return NULL;
    memcpy(copy, s, n + 1);
    return copy;
}

static hb_feature_t *hb_kmp_features(const int32_t *packed, int count)
{
    if (!packed || count <= 0) return NULL;
    hb_feature_t *features = (hb_feature_t *) calloc((size_t) count, sizeof(hb_feature_t));
    if (!features) return NULL;
    for (int i = 0; i < count; i++) {
        features[i].tag = (hb_tag_t) packed[i * 4];
        features[i].value = (uint32_t) packed[i * 4 + 1];
        features[i].start = (unsigned) packed[i * 4 + 2];
        features[i].end = (unsigned) packed[i * 4 + 3];
    }
    return features;
}

/* Splits a comma-separated shaper list into a NULL-terminated array. */
static char **hb_kmp_shapers(const char *shapers)
{
    if (!shapers || !*shapers) return NULL;
    size_t count = 1;
    for (const char *p = shapers; *p; p++) if (*p == ',') count++;
    char **copy = (char **) calloc(count + 1, sizeof(char *));
    if (!copy) return NULL;
    char *buffer = hb_kmp_strdup(shapers);
    if (!buffer) {
        free(copy);
        return NULL;
    }
    size_t index = 0;
    char *start = buffer;
    for (char *p = buffer;; p++) {
        if (*p == ',' || *p == 0) {
            int end = (*p == 0);
            *p = 0;
            while (*start == ' ') start++;
            if (*start) copy[index++] = start;
            if (end) break;
            start = p + 1;
        }
    }
    copy[index] = NULL;
    return copy;
}

static int hb_kmp_copy_bytes(hb_blob_t *blob, uint8_t *out, int capacity)
{
    if (!blob) return 0;
    unsigned int length = 0;
    const char *data = hb_blob_get_data(blob, &length);
    if (!data || length == 0) return 0;
    int n = (int) (length < (unsigned) capacity ? length : (unsigned) capacity);
    if (out && n > 0) memcpy(out, data, (size_t) n);
    return (int) length;
}

/* ==================== library / common ==================== */

char *hb_kmp_version_string(void)
{
    return hb_kmp_strdup(hb_version_string());
}

int hb_kmp_version_atleast(int major, int minor, int micro)
{
    return hb_version_atleast(major, minor, micro);
}

void hb_kmp_free_string(char *str)
{
    free(str);
}

hb_kmp_tag_t hb_kmp_tag_from_string(const char *str)
{
    return (hb_kmp_tag_t) hb_tag_from_string(str, -1);
}

char *hb_kmp_tag_to_string(hb_kmp_tag_t tag)
{
    char buf[5] = {0};
    hb_tag_to_string((hb_tag_t) tag, buf);
    buf[4] = 0;
    return hb_kmp_strdup(buf);
}

hb_kmp_handle_t hb_kmp_language_from_string(const char *str)
{
    return (hb_kmp_handle_t) hb_language_from_string(str, -1);
}

char *hb_kmp_language_to_string(hb_kmp_handle_t language)
{
    return hb_kmp_strdup(hb_language_to_string((hb_language_t) language));
}

hb_kmp_tag_t hb_kmp_script_from_string(const char *str)
{
    return (hb_kmp_tag_t) hb_script_from_string(str, -1);
}

char *hb_kmp_script_to_string(hb_kmp_tag_t script)
{
    char buf[5] = {0};
    hb_tag_to_string(hb_script_to_iso15924_tag((hb_script_t) script), buf);
    buf[4] = 0;
    return hb_kmp_strdup(buf);
}

int hb_kmp_script_get_horizontal_direction(hb_kmp_tag_t script)
{
    return (int) hb_script_get_horizontal_direction((hb_script_t) script);
}

int hb_kmp_feature_from_string(const char *str, int32_t *out)
{
    hb_feature_t feature;
    if (!hb_feature_from_string(str, -1, &feature)) return 0;
    if (out) {
        out[0] = (int32_t) feature.tag;
        out[1] = (int32_t) feature.value;
        out[2] = (int32_t) feature.start;
        out[3] = (int32_t) feature.end;
    }
    return 1;
}

char *hb_kmp_feature_to_string(hb_kmp_tag_t tag, uint32_t value, uint32_t start, uint32_t end)
{
    hb_feature_t feature;
    feature.tag = (hb_tag_t) tag;
    feature.value = value;
    feature.start = start;
    feature.end = end;
    char buf[128];
    hb_feature_to_string(&feature, buf, sizeof(buf));
    return hb_kmp_strdup(buf);
}

int hb_kmp_variation_from_string(const char *str, uint32_t *tag, float *value)
{
    hb_variation_t variation;
    if (!hb_variation_from_string(str, -1, &variation)) return 0;
    if (tag) *tag = (uint32_t) variation.tag;
    if (value) *value = variation.value;
    return 1;
}

char *hb_kmp_variation_to_string(uint32_t tag, float value)
{
    hb_variation_t variation;
    variation.tag = (hb_tag_t) tag;
    variation.value = value;
    char buf[128];
    hb_variation_to_string(&variation, buf, sizeof(buf));
    return hb_kmp_strdup(buf);
}

/* ==================== blob ==================== */

hb_kmp_handle_t hb_kmp_blob_create(const uint8_t *data, int length)
{
    return (hb_kmp_handle_t) hb_blob_create((const char *) data, (unsigned) length,
                                            HB_MEMORY_MODE_DUPLICATE, NULL, NULL);
}

hb_kmp_handle_t hb_kmp_blob_create_from_file(const char *path)
{
    return (hb_kmp_handle_t) hb_blob_create_from_file_or_fail(path);
}

hb_kmp_handle_t hb_kmp_blob_reference(hb_kmp_handle_t blob)
{
    return (hb_kmp_handle_t) hb_blob_reference((hb_blob_t *) blob);
}

void hb_kmp_blob_destroy(hb_kmp_handle_t blob)
{
    hb_blob_destroy((hb_blob_t *) blob);
}

int hb_kmp_blob_length(hb_kmp_handle_t blob)
{
    return (int) hb_blob_get_length((hb_blob_t *) blob);
}

int hb_kmp_blob_data(hb_kmp_handle_t blob, uint8_t *out, int capacity)
{
    return hb_kmp_copy_bytes((hb_blob_t *) blob, out, capacity);
}

hb_kmp_handle_t hb_kmp_blob_sub_blob(hb_kmp_handle_t blob, uint32_t offset, uint32_t length)
{
    return (hb_kmp_handle_t) hb_blob_create_sub_blob((hb_blob_t *) blob, offset, length);
}

/* ==================== face ==================== */

hb_kmp_handle_t hb_kmp_face_create(hb_kmp_handle_t blob, uint32_t index)
{
    return (hb_kmp_handle_t) hb_face_create((hb_blob_t *) blob, index);
}

hb_kmp_handle_t hb_kmp_face_create_from_file(const char *path, uint32_t index)
{
    return (hb_kmp_handle_t) hb_face_create_from_file_or_fail(path, index);
}

hb_kmp_handle_t hb_kmp_face_reference(hb_kmp_handle_t face)
{
    return (hb_kmp_handle_t) hb_face_reference((hb_face_t *) face);
}

void hb_kmp_face_destroy(hb_kmp_handle_t face)
{
    hb_face_destroy((hb_face_t *) face);
}

int hb_kmp_face_upem(hb_kmp_handle_t face)
{
    return (int) hb_face_get_upem((hb_face_t *) face);
}

int hb_kmp_face_glyph_count(hb_kmp_handle_t face)
{
    return (int) hb_face_get_glyph_count((hb_face_t *) face);
}

int hb_kmp_face_index(hb_kmp_handle_t face)
{
    return (int) hb_face_get_index((hb_face_t *) face);
}

int hb_kmp_face_table_tags(hb_kmp_handle_t face, hb_kmp_tag_t *out, int capacity)
{
    hb_tag_t local[256];
    unsigned int count = 256;
    hb_face_get_table_tags((hb_face_t *) face, 0, &count, local);
    if (out && capacity > 0) {
        unsigned int n = count < (unsigned int) capacity ? count : (unsigned int) capacity;
        for (unsigned int i = 0; i < n; i++) out[i] = (hb_kmp_tag_t) local[i];
    }
    return (int) count;
}

int hb_kmp_face_table_data(hb_kmp_handle_t face, hb_kmp_tag_t tag, uint8_t *out, int capacity)
{
    hb_blob_t *blob = hb_face_reference_table((hb_face_t *) face, (hb_tag_t) tag);
    int length = hb_kmp_copy_bytes(blob, out, capacity);
    hb_blob_destroy(blob);
    return length;
}

hb_kmp_handle_t hb_kmp_face_reference_blob(hb_kmp_handle_t face)
{
    return (hb_kmp_handle_t) hb_face_reference_blob((hb_face_t *) face);
}

/* ==================== font ==================== */

hb_kmp_handle_t hb_kmp_font_create(hb_kmp_handle_t face)
{
    return (hb_kmp_handle_t) hb_font_create((hb_face_t *) face);
}

hb_kmp_handle_t hb_kmp_font_create_sub_font(hb_kmp_handle_t parent)
{
    return (hb_kmp_handle_t) hb_font_create_sub_font((hb_font_t *) parent);
}

hb_kmp_handle_t hb_kmp_font_reference(hb_kmp_handle_t font)
{
    return (hb_kmp_handle_t) hb_font_reference((hb_font_t *) font);
}

void hb_kmp_font_destroy(hb_kmp_handle_t font)
{
    hb_font_destroy((hb_font_t *) font);
}

hb_kmp_handle_t hb_kmp_font_get_face(hb_kmp_handle_t font)
{
    hb_face_t *face = hb_font_get_face((hb_font_t *) font);
    return (hb_kmp_handle_t) (face ? hb_face_reference(face) : NULL);
}

hb_kmp_handle_t hb_kmp_font_get_parent(hb_kmp_handle_t font)
{
    hb_font_t *parent = hb_font_get_parent((hb_font_t *) font);
    return (hb_kmp_handle_t) (parent ? hb_font_reference(parent) : NULL);
}

int hb_kmp_font_set_parent(hb_kmp_handle_t font, hb_kmp_handle_t parent)
{
    hb_font_set_parent((hb_font_t *) font, (hb_font_t *) parent);
    return 1;
}

void hb_kmp_font_set_scale(hb_kmp_handle_t font, int x_scale, int y_scale)
{
    hb_font_set_scale((hb_font_t *) font, x_scale, y_scale);
}

int hb_kmp_font_get_scale_x(hb_kmp_handle_t font)
{
    int x = 0, y = 0;
    hb_font_get_scale((hb_font_t *) font, &x, &y);
    return x;
}

int hb_kmp_font_get_scale_y(hb_kmp_handle_t font)
{
    int x = 0, y = 0;
    hb_font_get_scale((hb_font_t *) font, &x, &y);
    return y;
}

void hb_kmp_font_set_ppem(hb_kmp_handle_t font, unsigned x_ppem, unsigned y_ppem)
{
    hb_font_set_ppem((hb_font_t *) font, x_ppem, y_ppem);
}

int hb_kmp_font_get_ppem_x(hb_kmp_handle_t font)
{
    unsigned int x = 0, y = 0;
    hb_font_get_ppem((hb_font_t *) font, &x, &y);
    return (int) x;
}

int hb_kmp_font_get_ppem_y(hb_kmp_handle_t font)
{
    unsigned int x = 0, y = 0;
    hb_font_get_ppem((hb_font_t *) font, &x, &y);
    return (int) y;
}

int hb_kmp_font_set_variations(hb_kmp_handle_t font, const int32_t *packed, int count)
{
    if (!packed || count <= 0) {
        hb_font_set_variations((hb_font_t *) font, NULL, 0);
        return 1;
    }
    hb_variation_t *variations = (hb_variation_t *) calloc((size_t) count, sizeof(hb_variation_t));
    if (!variations) return 0;
    for (int i = 0; i < count; i++) {
        variations[i].tag = (hb_tag_t) packed[i * 2];
        uint32_t bits = (uint32_t) packed[i * 2 + 1];
        memcpy(&variations[i].value, &bits, sizeof(float));
    }
    hb_font_set_variations((hb_font_t *) font, variations, (unsigned) count);
    free(variations);
    return 1;
}

int hb_kmp_font_set_variation(hb_kmp_handle_t font, hb_kmp_tag_t tag, float value)
{
    hb_font_set_variation((hb_font_t *) font, (hb_tag_t) tag, value);
    return 1;
}

int hb_kmp_font_get_glyph(hb_kmp_handle_t font, uint32_t unicode, uint32_t variation_selector)
{
    hb_codepoint_t glyph = 0;
    if (!hb_font_get_glyph((hb_font_t *) font, unicode, variation_selector, &glyph)) return -1;
    return (int) glyph;
}

int hb_kmp_font_get_nominal_glyph(hb_kmp_handle_t font, uint32_t unicode)
{
    hb_codepoint_t glyph = 0;
    if (!hb_font_get_nominal_glyph((hb_font_t *) font, unicode, &glyph)) return -1;
    return (int) glyph;
}

int hb_kmp_font_get_variation_glyph(hb_kmp_handle_t font, uint32_t unicode, uint32_t variation_selector)
{
    hb_codepoint_t glyph = 0;
    if (!hb_font_get_variation_glyph((hb_font_t *) font, unicode, variation_selector, &glyph)) return -1;
    return (int) glyph;
}

char *hb_kmp_font_get_glyph_name(hb_kmp_handle_t font, uint32_t glyph, unsigned max_length)
{
    if (max_length == 0) max_length = 64;
    char *name = (char *) malloc(max_length + 1);
    if (!name) return NULL;
    if (!hb_font_get_glyph_name((hb_font_t *) font, glyph, name, max_length)) {
        free(name);
        return NULL;
    }
    name[max_length] = 0;
    return name;
}

int hb_kmp_font_get_glyph_from_name(hb_kmp_handle_t font, const char *name)
{
    hb_codepoint_t glyph = 0;
    if (!hb_font_get_glyph_from_name((hb_font_t *) font, name, -1, &glyph)) return -1;
    return (int) glyph;
}

int hb_kmp_font_get_glyph_h_advance(hb_kmp_handle_t font, uint32_t glyph)
{
    return (int) hb_font_get_glyph_h_advance((hb_font_t *) font, glyph);
}

int hb_kmp_font_get_glyph_v_advance(hb_kmp_handle_t font, uint32_t glyph)
{
    return (int) hb_font_get_glyph_v_advance((hb_font_t *) font, glyph);
}

int hb_kmp_font_get_glyph_extents(hb_kmp_handle_t font, uint32_t glyph, int32_t *out)
{
    hb_glyph_extents_t extents;
    memset(&extents, 0, sizeof(extents));
    if (!hb_font_get_glyph_extents((hb_font_t *) font, glyph, &extents)) return 0;
    if (out) {
        out[0] = extents.x_bearing;
        out[1] = extents.y_bearing;
        out[2] = extents.width;
        out[3] = extents.height;
    }
    return 1;
}

int hb_kmp_font_get_extents(hb_kmp_handle_t font, int32_t *out)
{
    hb_font_extents_t extents;
    memset(&extents, 0, sizeof(extents));
    if (!hb_font_get_h_extents((hb_font_t *) font, &extents)) return 0;
    if (out) {
        out[0] = extents.ascender;
        out[1] = extents.descender;
        out[2] = extents.line_gap;
    }
    return 1;
}

int hb_kmp_font_get_glyph_contour_point(hb_kmp_handle_t font, uint32_t glyph, unsigned point_index,
                                        int32_t *x, int32_t *y)
{
    hb_position_t px = 0, py = 0;
    if (!hb_font_get_glyph_contour_point((hb_font_t *) font, glyph, point_index, &px, &py)) return 0;
    if (x) *x = px;
    if (y) *y = py;
    return 1;
}

int hb_kmp_font_get_glyph_h_origin(hb_kmp_handle_t font, uint32_t glyph, int32_t *x, int32_t *y)
{
    hb_position_t px = 0, py = 0;
    if (!hb_font_get_glyph_h_origin((hb_font_t *) font, glyph, &px, &py)) return 0;
    if (x) *x = px;
    if (y) *y = py;
    return 1;
}

void hb_kmp_font_set_synthetic_bold(hb_kmp_handle_t font, float x, float y, int in_place)
{
    hb_font_set_synthetic_bold((hb_font_t *) font, x, y, in_place);
}

void hb_kmp_font_set_synthetic_slant(hb_kmp_handle_t font, float slant)
{
    hb_font_set_synthetic_slant((hb_font_t *) font, slant);
}

/* ==================== buffer ==================== */

hb_kmp_handle_t hb_kmp_buffer_create(void)
{
    return (hb_kmp_handle_t) hb_buffer_create();
}

hb_kmp_handle_t hb_kmp_buffer_reference(hb_kmp_handle_t buffer)
{
    return (hb_kmp_handle_t) hb_buffer_reference((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_destroy(hb_kmp_handle_t buffer)
{
    hb_buffer_destroy((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_reset(hb_kmp_handle_t buffer)
{
    hb_buffer_reset((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_clear_contents(hb_kmp_handle_t buffer)
{
    hb_buffer_clear_contents((hb_buffer_t *) buffer);
}

int hb_kmp_buffer_pre_allocate(hb_kmp_handle_t buffer, int size)
{
    return hb_buffer_pre_allocate((hb_buffer_t *) buffer, (unsigned) size);
}

int hb_kmp_buffer_get_length(hb_kmp_handle_t buffer)
{
    return (int) hb_buffer_get_length((hb_buffer_t *) buffer);
}

int hb_kmp_buffer_has_positions(hb_kmp_handle_t buffer)
{
    return hb_buffer_has_positions((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_add_utf8(hb_kmp_handle_t buffer, const char *text, int text_length,
                            uint32_t item_offset, int item_length)
{
    hb_buffer_add_utf8((hb_buffer_t *) buffer, text, text_length, item_offset, item_length);
}

void hb_kmp_buffer_add_utf16(hb_kmp_handle_t buffer, const uint16_t *text, int text_length,
                             uint32_t item_offset, int item_length)
{
    hb_buffer_add_utf16((hb_buffer_t *) buffer, text, text_length, item_offset, item_length);
}

void hb_kmp_buffer_add_utf32(hb_kmp_handle_t buffer, const uint32_t *text, int text_length,
                             uint32_t item_offset, int item_length)
{
    hb_buffer_add_utf32((hb_buffer_t *) buffer, text, text_length, item_offset, item_length);
}

void hb_kmp_buffer_add_codepoints(hb_kmp_handle_t buffer, const uint32_t *text, int text_length,
                                  uint32_t item_offset, int item_length)
{
    hb_buffer_add_codepoints((hb_buffer_t *) buffer, text, text_length, item_offset, item_length);
}

void hb_kmp_buffer_set_direction(hb_kmp_handle_t buffer, int direction)
{
    hb_buffer_set_direction((hb_buffer_t *) buffer, (hb_direction_t) direction);
}

int hb_kmp_buffer_get_direction(hb_kmp_handle_t buffer)
{
    return (int) hb_buffer_get_direction((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_set_script(hb_kmp_handle_t buffer, hb_kmp_tag_t script)
{
    hb_buffer_set_script((hb_buffer_t *) buffer, (hb_script_t) script);
}

hb_kmp_tag_t hb_kmp_buffer_get_script(hb_kmp_handle_t buffer)
{
    return (hb_kmp_tag_t) hb_buffer_get_script((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_set_language(hb_kmp_handle_t buffer, const char *language)
{
    hb_language_t value = (language && *language)
            ? hb_language_from_string(language, -1)
            : HB_LANGUAGE_INVALID;
    hb_buffer_set_language((hb_buffer_t *) buffer, value);
}

char *hb_kmp_buffer_get_language(hb_kmp_handle_t buffer)
{
    return hb_kmp_strdup(hb_language_to_string(hb_buffer_get_language((hb_buffer_t *) buffer)));
}

void hb_kmp_buffer_set_cluster_level(hb_kmp_handle_t buffer, int level)
{
    hb_buffer_set_cluster_level((hb_buffer_t *) buffer, (hb_buffer_cluster_level_t) level);
}

int hb_kmp_buffer_get_cluster_level(hb_kmp_handle_t buffer)
{
    return (int) hb_buffer_get_cluster_level((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_set_flags(hb_kmp_handle_t buffer, int flags)
{
    hb_buffer_set_flags((hb_buffer_t *) buffer, (hb_buffer_flags_t) flags);
}

int hb_kmp_buffer_get_flags(hb_kmp_handle_t buffer)
{
    return (int) hb_buffer_get_flags((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_set_content_type(hb_kmp_handle_t buffer, int content_type)
{
    hb_buffer_set_content_type((hb_buffer_t *) buffer, (hb_buffer_content_type_t) content_type);
}

int hb_kmp_buffer_get_content_type(hb_kmp_handle_t buffer)
{
    return (int) hb_buffer_get_content_type((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_set_replacement_codepoint(hb_kmp_handle_t buffer, uint32_t replacement)
{
    hb_buffer_set_replacement_codepoint((hb_buffer_t *) buffer, replacement);
}

uint32_t hb_kmp_buffer_get_replacement_codepoint(hb_kmp_handle_t buffer)
{
    return hb_buffer_get_replacement_codepoint((hb_buffer_t *) buffer);
}

void hb_kmp_buffer_guess_segment_properties(hb_kmp_handle_t buffer)
{
    hb_buffer_guess_segment_properties((hb_buffer_t *) buffer);
}

int hb_kmp_buffer_glyph_infos(hb_kmp_handle_t buffer, int32_t *out, int capacity)
{
    unsigned int count = 0;
    hb_glyph_info_t *infos = hb_buffer_get_glyph_infos((hb_buffer_t *) buffer, &count);
    if (out && capacity > 0) {
        int n = (int) (count < (unsigned) capacity ? count : (unsigned) capacity);
        for (int i = 0; i < n; i++) {
            out[i * 6] = (int32_t) infos[i].codepoint;
            out[i * 6 + 1] = (int32_t) infos[i].cluster;
            out[i * 6 + 2] = (int32_t) infos[i].mask;
            out[i * 6 + 3] = (int32_t) hb_glyph_info_get_glyph_flags(&infos[i]);
            out[i * 6 + 4] = (int32_t) infos[i].var1.u32;
            out[i * 6 + 5] = (int32_t) infos[i].var2.u32;
        }
    }
    return (int) count;
}

int hb_kmp_buffer_glyph_positions(hb_kmp_handle_t buffer, int32_t *out, int capacity)
{
    unsigned int count = 0;
    hb_glyph_position_t *positions = hb_buffer_get_glyph_positions((hb_buffer_t *) buffer, &count);
    if (out && capacity > 0) {
        int n = (int) (count < (unsigned) capacity ? count : (unsigned) capacity);
        for (int i = 0; i < n; i++) {
            out[i * 5] = positions[i].x_advance;
            out[i * 5 + 1] = positions[i].y_advance;
            out[i * 5 + 2] = positions[i].x_offset;
            out[i * 5 + 3] = positions[i].y_offset;
            out[i * 5 + 4] = (int32_t) positions[i].var.u32;
        }
    }
    return (int) count;
}

char *hb_kmp_buffer_serialize_glyphs(hb_kmp_handle_t buffer, hb_kmp_handle_t font,
                                     uint32_t start, uint32_t end, int flags)
{
    unsigned int length = hb_buffer_get_length((hb_buffer_t *) buffer);
    unsigned int size = length * 128 + 256;
    for (;;) {
        char *buf = (char *) malloc((size_t) size + 1);
        if (!buf) return NULL;
        unsigned int consumed = 0;
        unsigned int written = hb_buffer_serialize_glyphs(
                (hb_buffer_t *) buffer, start, end, buf, size, &consumed,
                (hb_font_t *) font, HB_BUFFER_SERIALIZE_FORMAT_TEXT,
                (hb_buffer_serialize_flags_t) flags);
        unsigned int used = written < size ? written : size;
        buf[used] = 0;
        /* A full buffer means serialization may have been truncated. */
        if (used < size) return buf;
        free(buf);
        if (size > 0x3FFFFFFFu) return NULL;
        size *= 2;
    }
}

/* ==================== shaping ==================== */

void hb_kmp_shape(hb_kmp_handle_t font, hb_kmp_handle_t buffer,
                  const int32_t *features, int feature_count)
{
    hb_feature_t *f = hb_kmp_features(features, feature_count);
    hb_shape((hb_font_t *) font, (hb_buffer_t *) buffer, f, (unsigned) feature_count);
    free(f);
}

int hb_kmp_shape_full(hb_kmp_handle_t font, hb_kmp_handle_t buffer,
                      const int32_t *features, int feature_count,
                      const char *shapers)
{
    hb_feature_t *f = hb_kmp_features(features, feature_count);
    char **s = hb_kmp_shapers(shapers);
    int ok = hb_shape_full((hb_font_t *) font, (hb_buffer_t *) buffer,
                           f, (unsigned) feature_count, (const char *const *) s);
    free(f);
    if (s) {
        free(s[0]);
        free(s);
    }
    return ok;
}

int hb_kmp_shape_list_shapers_count(void)
{
    const char **shapers = hb_shape_list_shapers();
    int count = 0;
    if (shapers) while (shapers[count]) count++;
    return count;
}

char *hb_kmp_shape_list_shapers_get(int index)
{
    const char **shapers = hb_shape_list_shapers();
    int count = 0;
    if (shapers) while (shapers[count]) count++;
    if (index < 0 || index >= count) return NULL;
    return hb_kmp_strdup(shapers[index]);
}

static hb_shape_plan_t *hb_kmp_create_plan(hb_kmp_handle_t face, int direction, hb_kmp_tag_t script,
                                           const char *language,
                                           const int32_t *features, int feature_count,
                                           const char *shapers, int cached)
{
    hb_segment_properties_t props;
    memset(&props, 0, sizeof(props));
    props.direction = (hb_direction_t) direction;
    props.script = (hb_script_t) script;
    props.language = hb_language_from_string(language, -1);
    hb_feature_t *f = hb_kmp_features(features, feature_count);
    char **s = hb_kmp_shapers(shapers);
    hb_shape_plan_t *plan = cached
            ? hb_shape_plan_create_cached((hb_face_t *) face, &props, f, (unsigned) feature_count, (const char *const *) s)
            : hb_shape_plan_create((hb_face_t *) face, &props, f, (unsigned) feature_count, (const char *const *) s);
    free(f);
    if (s) {
        free(s[0]);
        free(s);
    }
    return plan;
}

hb_kmp_handle_t hb_kmp_shape_plan_create(hb_kmp_handle_t face, int direction, hb_kmp_tag_t script,
                                         const char *language,
                                         const int32_t *features, int feature_count,
                                         const char *shapers)
{
    return (hb_kmp_handle_t) hb_kmp_create_plan(face, direction, script, language,
                                                features, feature_count, shapers, 0);
}

hb_kmp_handle_t hb_kmp_shape_plan_create_cached(hb_kmp_handle_t face, int direction, hb_kmp_tag_t script,
                                                const char *language,
                                                const int32_t *features, int feature_count,
                                                const char *shapers)
{
    return (hb_kmp_handle_t) hb_kmp_create_plan(face, direction, script, language,
                                                features, feature_count, shapers, 1);
}

hb_kmp_handle_t hb_kmp_shape_plan_reference(hb_kmp_handle_t plan)
{
    return (hb_kmp_handle_t) hb_shape_plan_reference((hb_shape_plan_t *) plan);
}

void hb_kmp_shape_plan_destroy(hb_kmp_handle_t plan)
{
    hb_shape_plan_destroy((hb_shape_plan_t *) plan);
}

int hb_kmp_shape_plan_execute(hb_kmp_handle_t plan, hb_kmp_handle_t font, hb_kmp_handle_t buffer,
                              const int32_t *features, int feature_count)
{
    hb_feature_t *f = hb_kmp_features(features, feature_count);
    int ok = hb_shape_plan_execute((hb_shape_plan_t *) plan, (hb_font_t *) font,
                                   (hb_buffer_t *) buffer, f, (unsigned) feature_count);
    free(f);
    return ok;
}

char *hb_kmp_shape_plan_get_shaper(hb_kmp_handle_t plan)
{
    return hb_kmp_strdup(hb_shape_plan_get_shaper((hb_shape_plan_t *) plan));
}

/* ==================== set ==================== */

hb_kmp_handle_t hb_kmp_set_create(void)
{
    return (hb_kmp_handle_t) hb_set_create();
}

hb_kmp_handle_t hb_kmp_set_reference(hb_kmp_handle_t set)
{
    return (hb_kmp_handle_t) hb_set_reference((hb_set_t *) set);
}

void hb_kmp_set_destroy(hb_kmp_handle_t set)
{
    hb_set_destroy((hb_set_t *) set);
}

void hb_kmp_set_clear(hb_kmp_handle_t set)
{
    hb_set_clear((hb_set_t *) set);
}

void hb_kmp_set_invert(hb_kmp_handle_t set)
{
    hb_set_invert((hb_set_t *) set);
}

int hb_kmp_set_is_inverted(hb_kmp_handle_t set)
{
    return hb_set_is_inverted((hb_set_t *) set);
}

void hb_kmp_set_add(hb_kmp_handle_t set, uint32_t codepoint)
{
    hb_set_add((hb_set_t *) set, codepoint);
}

void hb_kmp_set_add_range(hb_kmp_handle_t set, uint32_t first, uint32_t last)
{
    hb_set_add_range((hb_set_t *) set, first, last);
}

void hb_kmp_set_add_sorted_array(hb_kmp_handle_t set, const uint32_t *values, int count)
{
    if (values && count > 0)
        hb_set_add_sorted_array((hb_set_t *) set, values, (unsigned) count);
}

int hb_kmp_set_has(hb_kmp_handle_t set, uint32_t codepoint)
{
    return hb_set_has((hb_set_t *) set, codepoint);
}

void hb_kmp_set_del(hb_kmp_handle_t set, uint32_t codepoint)
{
    hb_set_del((hb_set_t *) set, codepoint);
}

void hb_kmp_set_del_range(hb_kmp_handle_t set, uint32_t first, uint32_t last)
{
    hb_set_del_range((hb_set_t *) set, first, last);
}

int hb_kmp_set_get_population(hb_kmp_handle_t set)
{
    return (int) hb_set_get_population((hb_set_t *) set);
}

uint32_t hb_kmp_set_get_min(hb_kmp_handle_t set)
{
    return hb_set_get_min((hb_set_t *) set);
}

uint32_t hb_kmp_set_get_max(hb_kmp_handle_t set)
{
    return hb_set_get_max((hb_set_t *) set);
}

int hb_kmp_set_is_empty(hb_kmp_handle_t set)
{
    return hb_set_is_empty((hb_set_t *) set);
}

int hb_kmp_set_next(hb_kmp_handle_t set, uint32_t *codepoint)
{
    return hb_set_next((hb_set_t *) set, codepoint);
}

void hb_kmp_set_union(hb_kmp_handle_t set, hb_kmp_handle_t other)
{
    hb_set_union((hb_set_t *) set, (hb_set_t *) other);
}

void hb_kmp_set_intersect(hb_kmp_handle_t set, hb_kmp_handle_t other)
{
    hb_set_intersect((hb_set_t *) set, (hb_set_t *) other);
}

void hb_kmp_set_subtract(hb_kmp_handle_t set, hb_kmp_handle_t other)
{
    hb_set_subtract((hb_set_t *) set, (hb_set_t *) other);
}

int hb_kmp_set_iterate(hb_kmp_handle_t set, uint32_t *out, int capacity)
{
    uint32_t codepoint = HB_SET_VALUE_INVALID;
    int total = 0;
    while (hb_set_next((hb_set_t *) set, &codepoint)) {
        if (out && total < capacity) out[total] = codepoint;
        total++;
    }
    return total;
}

int hb_kmp_set_equals(hb_kmp_handle_t set, hb_kmp_handle_t other)
{
    return hb_set_is_equal((hb_set_t *) set, (hb_set_t *) other);
}

/* ==================== map ==================== */

hb_kmp_handle_t hb_kmp_map_create(void)
{
    return (hb_kmp_handle_t) hb_map_create();
}

hb_kmp_handle_t hb_kmp_map_reference(hb_kmp_handle_t map)
{
    return (hb_kmp_handle_t) hb_map_reference((hb_map_t *) map);
}

void hb_kmp_map_destroy(hb_kmp_handle_t map)
{
    hb_map_destroy((hb_map_t *) map);
}

void hb_kmp_map_clear(hb_kmp_handle_t map)
{
    hb_map_clear((hb_map_t *) map);
}

void hb_kmp_map_set(hb_kmp_handle_t map, uint32_t key, uint32_t value)
{
    hb_map_set((hb_map_t *) map, key, value);
}

uint32_t hb_kmp_map_get(hb_kmp_handle_t map, uint32_t key)
{
    return hb_map_get((hb_map_t *) map, key);
}

int hb_kmp_map_has(hb_kmp_handle_t map, uint32_t key)
{
    return hb_map_has((hb_map_t *) map, key);
}

void hb_kmp_map_del(hb_kmp_handle_t map, uint32_t key)
{
    hb_map_del((hb_map_t *) map, key);
}

int hb_kmp_map_get_population(hb_kmp_handle_t map)
{
    return (int) hb_map_get_population((hb_map_t *) map);
}

int hb_kmp_map_is_empty(hb_kmp_handle_t map)
{
    return hb_map_is_empty((hb_map_t *) map);
}

int hb_kmp_map_equals(hb_kmp_handle_t map, hb_kmp_handle_t other)
{
    return hb_map_is_equal((hb_map_t *) map, (hb_map_t *) other);
}

int hb_kmp_map_entries(hb_kmp_handle_t map, uint32_t *out, int capacity)
{
    int idx = -1, total = 0;
    hb_codepoint_t key = 0, value = 0;
    while (hb_map_next((hb_map_t *) map, &idx, &key, &value)) {
        if (out && total < capacity) {
            out[total * 2] = key;
            out[total * 2 + 1] = value;
        }
        total++;
    }
    return total;
}

/* ==================== unicode ==================== */

hb_kmp_tag_t hb_kmp_unicode_script(uint32_t codepoint)
{
    return (hb_kmp_tag_t) hb_unicode_script(hb_unicode_funcs_get_default(), codepoint);
}

int hb_kmp_unicode_general_category(uint32_t codepoint)
{
    return (int) hb_unicode_general_category(hb_unicode_funcs_get_default(), codepoint);
}

int hb_kmp_unicode_combining_class(uint32_t codepoint)
{
    return (int) hb_unicode_combining_class(hb_unicode_funcs_get_default(), codepoint);
}

uint32_t hb_kmp_unicode_mirroring(uint32_t codepoint)
{
    return hb_unicode_mirroring(hb_unicode_funcs_get_default(), codepoint);
}

int hb_kmp_unicode_compose(uint32_t a, uint32_t b, uint32_t *ab)
{
    hb_codepoint_t composed = 0;
    if (!hb_unicode_compose(hb_unicode_funcs_get_default(), a, b, &composed)) return 0;
    if (ab) *ab = composed;
    return 1;
}

int hb_kmp_unicode_decompose(uint32_t ab, uint32_t *a, uint32_t *b)
{
    hb_codepoint_t first = 0, second = 0;
    if (!hb_unicode_decompose(hb_unicode_funcs_get_default(), ab, &first, &second)) return 0;
    if (a) *a = first;
    if (b) *b = second;
    return 1;
}
