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
 * Extension dispatcher. New API groups are reachable through the generic
 * hb_kmp_call/hb_kmp_call_buffer/hb_kmp_call_string entry points so JNI and
 * Emscripten need only three stable exports. Values are packed little-endian.
 */

#include "hb_kmp_api.h"

#include "hb.h"
#include "hb-ot.h"
#include "hb-subset.h"
#include "hb-aat.h"

#include <math.h>
#include <stdlib.h>
#include <string.h>

#define P(v) ((uintptr_t) (v))
#define HP(type, v) ((type *) (uintptr_t) (v))
#define L(v) ((hb_language_t) (uintptr_t) (v))
#define U32(v) ((uint32_t) (v))
#define I32(v) ((int32_t) (v))

typedef struct {
    uint8_t *out;
    uint32_t cap;
    uint32_t len;
} writer_t;

/* Paint callbacks receive this; writer_t must stay first so draw callbacks
 * can keep treating the data pointer as a writer_t. */
typedef struct {
    writer_t w;
    hb_draw_funcs_t *clip_draw;
} paint_ctx_t;

static void w_raw(writer_t *w, const void *src, uint32_t n)
{
    if (n && src && w->out && w->len <= w->cap && n <= w->cap - w->len)
        memcpy(w->out + w->len, src, n);
    w->len += n;
}

static void w_u32(writer_t *w, uint32_t v)
{
    uint8_t b[4] = { (uint8_t) v, (uint8_t) (v >> 8), (uint8_t) (v >> 16), (uint8_t) (v >> 24) };
    w_raw(w, b, 4);
}

static void w_i32(writer_t *w, int32_t v) { w_u32(w, (uint32_t) v); }

static void w_f32(writer_t *w, float v)
{
    uint32_t bits;
    memcpy(&bits, &v, 4);
    w_u32(w, bits);
}

static void w_u64(writer_t *w, uint64_t v)
{
    w_u32(w, (uint32_t) v);
    w_u32(w, (uint32_t) (v >> 32));
}

static float f32(hb_kmp_word_t v)
{
    float out;
    uint32_t bits = (uint32_t) v;
    memcpy(&out, &bits, 4);
    return out;
}

static uint32_t f32_bits(float v)
{
    uint32_t out;
    memcpy(&out, &v, 4);
    return out;
}

static void draw_move_to(hb_draw_funcs_t *, void *data, hb_draw_state_t *, float x, float y, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 0); w_f32(w, x); w_f32(w, y);
}

static void draw_line_to(hb_draw_funcs_t *, void *data, hb_draw_state_t *, float x, float y, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 1); w_f32(w, x); w_f32(w, y);
}

static void draw_quadratic_to(hb_draw_funcs_t *, void *data, hb_draw_state_t *,
                              float cx, float cy, float x, float y, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 2); w_f32(w, cx); w_f32(w, cy); w_f32(w, x); w_f32(w, y);
}

static void draw_cubic_to(hb_draw_funcs_t *, void *data, hb_draw_state_t *,
                          float c1x, float c1y, float c2x, float c2y, float x, float y, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 3); w_f32(w, c1x); w_f32(w, c1y); w_f32(w, c2x); w_f32(w, c2y); w_f32(w, x); w_f32(w, y);
}

static void draw_close_path(hb_draw_funcs_t *, void *data, hb_draw_state_t *, void *)
{
    w_u32((writer_t *) data, 4);
}

/* Paint callbacks serialize the paint tree into the same writer. */

static hb_draw_funcs_t *create_draw_funcs(void)
{
    hb_draw_funcs_t *funcs = hb_draw_funcs_create();
    hb_draw_funcs_set_move_to_func(funcs, draw_move_to, NULL, NULL);
    hb_draw_funcs_set_line_to_func(funcs, draw_line_to, NULL, NULL);
    hb_draw_funcs_set_quadratic_to_func(funcs, draw_quadratic_to, NULL, NULL);
    hb_draw_funcs_set_cubic_to_func(funcs, draw_cubic_to, NULL, NULL);
    hb_draw_funcs_set_close_path_func(funcs, draw_close_path, NULL, NULL);
    hb_draw_funcs_make_immutable(funcs);
    return funcs;
}

static void paint_push_transform(hb_paint_funcs_t *, void *data,
                                 float xx, float yx, float xy, float yy, float dx, float dy, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 10); w_f32(w, xx); w_f32(w, yx); w_f32(w, xy); w_f32(w, yy); w_f32(w, dx); w_f32(w, dy);
}

static void paint_pop_transform(hb_paint_funcs_t *, void *data, void *)
{ w_u32((writer_t *) data, 11); }

static hb_bool_t paint_color_glyph(hb_paint_funcs_t *, void *data, hb_codepoint_t glyph, hb_font_t *, void *)
{ writer_t *w = (writer_t *) data; w_u32(w, 12); w_u32(w, glyph); return 1; }

static void paint_fill_glyph(hb_paint_funcs_t *, void *data, hb_codepoint_t glyph,
                             hb_font_t *, hb_bool_t foreground, hb_color_t color, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 13); w_u32(w, glyph); w_u32(w, foreground); w_u32(w, (uint32_t) color);
}

static void paint_push_clip_glyph(hb_paint_funcs_t *, void *data, hb_codepoint_t glyph, hb_font_t *, void *)
{ writer_t *w = (writer_t *) data; w_u32(w, 14); w_u32(w, glyph); }

static void paint_push_clip_rectangle(hb_paint_funcs_t *, void *data,
                                      float xmin, float ymin, float xmax, float ymax, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 15); w_f32(w, xmin); w_f32(w, ymin); w_f32(w, xmax); w_f32(w, ymax);
}

static hb_draw_funcs_t *paint_push_clip_path_start(hb_paint_funcs_t *, void *data, void **draw_data, void *)
{
    paint_ctx_t *ctx = (paint_ctx_t *) data;
    w_u32(&ctx->w, 16);
    *draw_data = &ctx->w;
    return ctx->clip_draw;
}

static void paint_push_clip_path_end(hb_paint_funcs_t *, void *data, void *)
{ w_u32((writer_t *) data, 17); }

static void paint_pop_clip(hb_paint_funcs_t *, void *data, void *)
{ w_u32((writer_t *) data, 18); }

static void paint_color(hb_paint_funcs_t *, void *data, hb_bool_t foreground, hb_color_t color, void *)
{ writer_t *w = (writer_t *) data; w_u32(w, 19); w_u32(w, foreground); w_u32(w, (uint32_t) color); }

static void paint_write_color_line(writer_t *w, hb_color_line_t *line)
{
    unsigned count = hb_color_line_get_color_stops(line, 0, NULL, NULL);
    hb_color_stop_t *stops = count
        ? (hb_color_stop_t *) calloc(count, sizeof(hb_color_stop_t))
        : NULL;
    w_u32(w, hb_color_line_get_extend(line));
    if (!stops) { w_u32(w, 0); return; }
    unsigned got = count;
    hb_color_line_get_color_stops(line, 0, &got, stops);
    w_u32(w, got);
    for (unsigned i = 0; i < got && i < count; i++) {
        w_f32(w, stops[i].offset);
        w_u32(w, stops[i].is_foreground);
        w_u32(w, (uint32_t) stops[i].color);
    }
    free(stops);
}

static void paint_linear_gradient(hb_paint_funcs_t *, void *data, hb_color_line_t *line,
                                  float x0, float y0, float x1, float y1, float x2, float y2, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 20); paint_write_color_line(w, line);
    w_f32(w, x0); w_f32(w, y0); w_f32(w, x1); w_f32(w, y1); w_f32(w, x2); w_f32(w, y2);
}

static void paint_radial_gradient(hb_paint_funcs_t *, void *data, hb_color_line_t *line,
                                  float x0, float y0, float r0, float x1, float y1, float r1, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 21); paint_write_color_line(w, line);
    w_f32(w, x0); w_f32(w, y0); w_f32(w, r0); w_f32(w, x1); w_f32(w, y1); w_f32(w, r1);
}

static void paint_sweep_gradient(hb_paint_funcs_t *, void *data, hb_color_line_t *line,
                                 float x0, float y0, float start, float end, void *)
{
    writer_t *w = (writer_t *) data;
    w_u32(w, 22); paint_write_color_line(w, line);
    w_f32(w, x0); w_f32(w, y0); w_f32(w, start); w_f32(w, end);
}

static void paint_push_group(hb_paint_funcs_t *, void *data, void *)
{ w_u32((writer_t *) data, 23); }

static void paint_push_group_for(hb_paint_funcs_t *, void *data, hb_paint_composite_mode_t mode, void *)
{ writer_t *w = (writer_t *) data; w_u32(w, 24); w_u32(w, (uint32_t) mode); }

static void paint_pop_group(hb_paint_funcs_t *, void *data, hb_paint_composite_mode_t mode, void *)
{ writer_t *w = (writer_t *) data; w_u32(w, 25); w_u32(w, (uint32_t) mode); }

static hb_bool_t paint_image(hb_paint_funcs_t *, void *data, hb_blob_t *image,
                             unsigned width, unsigned height, hb_tag_t format, float slant,
                             hb_glyph_extents_t *extents, void *)
{
    writer_t *w = (writer_t *) data;
    unsigned length = 0;
    const char *bytes = hb_blob_get_data(image, &length);
    w_u32(w, 26);
    w_u32(w, format); w_u32(w, width); w_u32(w, height); w_f32(w, slant);
    w_u32(w, extents ? 1 : 0);
    if (extents) {
        w_i32(w, extents->x_bearing); w_i32(w, extents->y_bearing);
        w_i32(w, extents->width); w_i32(w, extents->height);
    }
    w_u32(w, length);
    w_raw(w, bytes, length);
    return 1;
}

static hb_face_t *F(hb_kmp_word_t v) { return HP(hb_face_t, v); }
static hb_font_t *FT(hb_kmp_word_t v) { return HP(hb_font_t, v); }
static hb_set_t *S(hb_kmp_word_t v) { return HP(hb_set_t, v); }
static hb_map_t *M(hb_kmp_word_t v) { return HP(hb_map_t, v); }
static hb_blob_t *B(hb_kmp_word_t v) { return HP(hb_blob_t, v); }
static hb_subset_input_t *SI(hb_kmp_word_t v) { return HP(hb_subset_input_t, v); }
static hb_subset_plan_t *SP(hb_kmp_word_t v) { return HP(hb_subset_plan_t, v); }
static hb_shape_plan_t *SH(hb_kmp_word_t v) { return HP(hb_shape_plan_t, v); }

static char *dup_cstr(const char *s)
{
    if (!s) return NULL;
    size_t n = strlen(s);
    char *out = (char *) malloc(n + 1);
    if (!out) return NULL;
    memcpy(out, s, n + 1);
    return out;
}

/* ==================== scalar dispatcher ==================== */

hb_kmp_word_t hb_kmp_call(const char *op,
                          hb_kmp_word_t a0, hb_kmp_word_t a1,
                          hb_kmp_word_t a2, hb_kmp_word_t a3,
                          hb_kmp_word_t a4)
{
    (void) a4;

    if (!strcmp(op, "common.language_default"))
        return P(hb_language_get_default());
    if (!strcmp(op, "common.language_matches"))
        return hb_language_matches(L(a0), L(a1));
    if (!strcmp(op, "common.script_from_iso15924_tag"))
        return hb_script_from_iso15924_tag((hb_tag_t) a0);
    if (!strcmp(op, "common.script_to_iso15924_tag"))
        return hb_script_to_iso15924_tag((hb_script_t) a0);
    if (!strcmp(op, "common.direction_to_string"))
        return P(hb_direction_to_string((hb_direction_t) a0));
    if (!strcmp(op, "common.color_alpha"))
        return hb_color_get_alpha((hb_color_t) a0);
    if (!strcmp(op, "common.color_red"))
        return hb_color_get_red((hb_color_t) a0);
    if (!strcmp(op, "common.color_green"))
        return hb_color_get_green((hb_color_t) a0);
    if (!strcmp(op, "common.color_blue"))
        return hb_color_get_blue((hb_color_t) a0);

    if (!strcmp(op, "blob.empty"))
        return P(hb_blob_get_empty());
    if (!strcmp(op, "blob.immutable"))
        return hb_blob_is_immutable(B(a0));
    if (!strcmp(op, "blob.make_immutable"))
        return hb_blob_make_immutable(B(a0)), 0;

    if (!strcmp(op, "face.empty"))
        return P(hb_face_get_empty());
    if (!strcmp(op, "face.immutable"))
        return hb_face_is_immutable(F(a0));
    if (!strcmp(op, "face.make_immutable"))
        return hb_face_make_immutable(F(a0)), 0;
    if (!strcmp(op, "face.count"))
        return hb_face_count(B(a0));
    if (!strcmp(op, "face.collect_unicodes"))
        return hb_face_collect_unicodes(F(a0), S(a1)), 0;
    if (!strcmp(op, "face.collect_variation_selectors"))
        return hb_face_collect_variation_selectors(F(a0), S(a1)), 0;
    if (!strcmp(op, "face.collect_variation_unicodes"))
        return hb_face_collect_variation_unicodes(F(a0), (hb_codepoint_t) a1, S(a2)), 0;
    if (!strcmp(op, "face.builder_create"))
        return P(hb_face_builder_create());
    if (!strcmp(op, "face.builder_add_table"))
        return hb_face_builder_add_table(F(a0), (hb_tag_t) a1, B(a2));

    if (!strcmp(op, "font.ptem"))
        return f32_bits(hb_font_get_ptem(FT(a0)));
    if (!strcmp(op, "font.set_ptem"))
        return hb_font_set_ptem(FT(a0), f32(a1)), 0;
    if (!strcmp(op, "font.ot_funcs"))
        return hb_ot_font_set_funcs(FT(a0)), 0;
    if (!strcmp(op, "font.glyph_h_advance"))
        return hb_font_get_glyph_h_advance(FT(a0), (hb_codepoint_t) a1);
    if (!strcmp(op, "font.glyph_v_advance"))
        return hb_font_get_glyph_v_advance(FT(a0), (hb_codepoint_t) a1);
    if (!strcmp(op, "font.glyph_h_kerning"))
        return hb_font_get_glyph_h_kerning(FT(a0), (hb_codepoint_t) a1, (hb_codepoint_t) a2);
    if (!strcmp(op, "font.glyph_v_kerning"))
        return hb_font_get_glyph_v_kerning(FT(a0), (hb_codepoint_t) a1, (hb_codepoint_t) a2);
    if (!strcmp(op, "font.var_named_instance"))
        return hb_font_get_var_named_instance(FT(a0));
    if (!strcmp(op, "font.set_var_named_instance"))
        return hb_font_set_var_named_instance(FT(a0), (unsigned) a1), 0;

    if (!strcmp(op, "buffer.empty"))
        return P(hb_buffer_get_empty());
    if (!strcmp(op, "buffer.create_similar"))
        return P(hb_buffer_create_similar(HP(hb_buffer_t, a0)));
    if (!strcmp(op, "buffer.reverse"))
        return hb_buffer_reverse(HP(hb_buffer_t, a0)), 0;
    if (!strcmp(op, "buffer.reverse_range"))
        return hb_buffer_reverse_range(HP(hb_buffer_t, a0), (unsigned) a1, (unsigned) a2), 0;
    if (!strcmp(op, "buffer.reverse_clusters"))
        return hb_buffer_reverse_clusters(HP(hb_buffer_t, a0)), 0;
    if (!strcmp(op, "buffer.normalize_glyphs"))
        return hb_buffer_normalize_glyphs(HP(hb_buffer_t, a0)), 0;
    if (!strcmp(op, "buffer.append"))
        return hb_buffer_append(HP(hb_buffer_t, a0), HP(hb_buffer_t, a1), (unsigned) a2, (unsigned) a3), 0;
    if (!strcmp(op, "buffer.invisible_glyph"))
        return hb_buffer_get_invisible_glyph(HP(hb_buffer_t, a0));
    if (!strcmp(op, "buffer.set_invisible_glyph"))
        return hb_buffer_set_invisible_glyph(HP(hb_buffer_t, a0), (hb_codepoint_t) a1), 0;
    if (!strcmp(op, "buffer.not_found_glyph"))
        return hb_buffer_get_not_found_glyph(HP(hb_buffer_t, a0));
    if (!strcmp(op, "buffer.set_not_found_glyph"))
        return hb_buffer_set_not_found_glyph(HP(hb_buffer_t, a0), (hb_codepoint_t) a1), 0;

    if (!strcmp(op, "set.empty"))
        return P(hb_set_get_empty());
    if (!strcmp(op, "set.copy"))
        return P(hb_set_copy(S(a0)));
    if (!strcmp(op, "set.allocation_successful"))
        return hb_set_allocation_successful(S(a0));
    if (!strcmp(op, "set.intersects"))
        return hb_set_intersects(S(a0), S(a1));
    if (!strcmp(op, "set.is_subset"))
        return hb_set_is_subset(S(a0), S(a1));
    if (!strcmp(op, "set.symmetric_difference"))
        return hb_set_symmetric_difference(S(a0), S(a1)), 0;
    if (!strcmp(op, "set.hash"))
        return hb_set_hash(S(a0));

    if (!strcmp(op, "map.empty"))
        return P(hb_map_get_empty());
    if (!strcmp(op, "map.copy"))
        return P(hb_map_copy(M(a0)));
    if (!strcmp(op, "map.allocation_successful"))
        return hb_map_allocation_successful(M(a0));
    if (!strcmp(op, "map.hash"))
        return hb_map_hash(M(a0));
    if (!strcmp(op, "map.update"))
        return hb_map_update(M(a0), M(a1)), 0;


    if (!strcmp(op, "ot.metrics.variation"))
        return f32_bits(hb_ot_metrics_get_variation(FT(a0), (hb_ot_metrics_tag_t) a1));
    if (!strcmp(op, "ot.metrics.x_variation"))
        return hb_ot_metrics_get_x_variation(FT(a0), (hb_ot_metrics_tag_t) a1);
    if (!strcmp(op, "ot.metrics.y_variation"))
        return hb_ot_metrics_get_y_variation(FT(a0), (hb_ot_metrics_tag_t) a1);

    if (!strcmp(op, "ot.var.has_data"))
        return hb_ot_var_has_data(F(a0));
    if (!strcmp(op, "ot.var.axis_count"))
        return hb_ot_var_get_axis_count(F(a0));
    if (!strcmp(op, "ot.var.named_instance_count"))
        return hb_ot_var_get_named_instance_count(F(a0));
    if (!strcmp(op, "ot.var.named_instance_subfamily_name_id"))
        return hb_ot_var_named_instance_get_subfamily_name_id(F(a0), (unsigned) a1);
    if (!strcmp(op, "ot.var.named_instance_postscript_name_id"))
        return hb_ot_var_named_instance_get_postscript_name_id(F(a0), (unsigned) a1);

    if (!strcmp(op, "ot.color.has_palettes"))
        return hb_ot_color_has_palettes(F(a0));
    if (!strcmp(op, "ot.color.palette_count"))
        return hb_ot_color_palette_get_count(F(a0));
    if (!strcmp(op, "ot.color.palette_name_id"))
        return hb_ot_color_palette_get_name_id(F(a0), (unsigned) a1);
    if (!strcmp(op, "ot.color.palette_color_name_id"))
        return hb_ot_color_palette_color_get_name_id(F(a0), (unsigned) a1);
    if (!strcmp(op, "ot.color.palette_flags"))
        return hb_ot_color_palette_get_flags(F(a0), (unsigned) a1);
    if (!strcmp(op, "ot.color.has_layers"))
        return hb_ot_color_has_layers(F(a0));
    if (!strcmp(op, "ot.color.has_paint"))
        return hb_ot_color_has_paint(F(a0));
    if (!strcmp(op, "ot.color.glyph_has_paint"))
        return hb_ot_color_glyph_has_paint(F(a0), (hb_codepoint_t) a1);
    if (!strcmp(op, "ot.color.has_svg"))
        return hb_ot_color_has_svg(F(a0));
    if (!strcmp(op, "ot.color.svg_document_count"))
        return hb_ot_color_get_svg_document_count(F(a0));
    if (!strcmp(op, "ot.color.has_png"))
        return hb_ot_color_has_png(F(a0));
    if (!strcmp(op, "ot.color.glyph_svg"))
        return P(hb_ot_color_glyph_reference_svg(F(a0), (hb_codepoint_t) a1));
    if (!strcmp(op, "ot.color.glyph_png"))
        return P(hb_ot_color_glyph_reference_png(FT(a0), (hb_codepoint_t) a1));

    if (!strcmp(op, "ot.math.has_data"))
        return hb_ot_math_has_data(F(a0));
    if (!strcmp(op, "ot.math.constant"))
        return hb_ot_math_get_constant(FT(a0), (hb_ot_math_constant_t) a1);
    if (!strcmp(op, "ot.math.italics_correction"))
        return hb_ot_math_get_glyph_italics_correction(FT(a0), (hb_codepoint_t) a1);
    if (!strcmp(op, "ot.math.top_accent_attachment"))
        return hb_ot_math_get_glyph_top_accent_attachment(FT(a0), (hb_codepoint_t) a1);
    if (!strcmp(op, "ot.math.is_extended_shape"))
        return hb_ot_math_is_glyph_extended_shape(F(a0), (hb_codepoint_t) a1);
    if (!strcmp(op, "ot.math.glyph_kerning"))
        return hb_ot_math_get_glyph_kerning(FT(a0), (hb_codepoint_t) a1, (hb_ot_math_kern_t) a2, (hb_position_t) a3);
    if (!strcmp(op, "ot.math.min_connector_overlap"))
        return hb_ot_math_get_min_connector_overlap(FT(a0), (hb_direction_t) a1);

    if (!strcmp(op, "ot.aat.has_substitution"))
        return hb_aat_layout_has_substitution(F(a0));
    if (!strcmp(op, "ot.aat.has_positioning"))
        return hb_aat_layout_has_positioning(F(a0));
    if (!strcmp(op, "ot.aat.has_tracking"))
        return hb_aat_layout_has_tracking(F(a0));
    if (!strcmp(op, "ot.aat.feature_type_name_id"))
        return hb_aat_layout_feature_type_get_name_id(F(a0), (hb_aat_layout_feature_type_t) a1);

    if (!strcmp(op, "style.value"))
        return f32_bits(hb_style_get_value(FT(a0), (hb_style_tag_t) a1));

    if (!strcmp(op, "ot.layout.has_glyph_classes"))
        return hb_ot_layout_has_glyph_classes(F(a0));
    if (!strcmp(op, "ot.layout.glyph_class"))
        return hb_ot_layout_get_glyph_class(F(a0), (hb_codepoint_t) a1);
    if (!strcmp(op, "ot.layout.lookup_count"))
        return hb_ot_layout_table_get_lookup_count(F(a0), (hb_tag_t) a1);
    if (!strcmp(op, "ot.layout.glyphs_in_class")) {
        hb_set_t *glyphs = hb_set_create();
        hb_ot_layout_get_glyphs_in_class(F(a0), (hb_ot_layout_glyph_class_t) a1, glyphs);
        return P(glyphs);
    }
    if (!strcmp(op, "ot.layout.has_substitution"))
        return hb_ot_layout_has_substitution(F(a0));
    if (!strcmp(op, "ot.layout.has_positioning"))
        return hb_ot_layout_has_positioning(F(a0));
    if (!strcmp(op, "ot.layout.optical_bound"))
        return hb_ot_layout_lookup_get_optical_bound(FT(a0), (unsigned) a1, (hb_direction_t) a2, (hb_codepoint_t) a3);
    if (!strcmp(op, "ot.layout.horizontal_baseline_tag"))
        return hb_ot_layout_get_horizontal_baseline_tag_for_script((hb_script_t) a0);
    if (!strcmp(op, "ot.layout.tag_to_script"))
        return hb_ot_tag_to_script((hb_tag_t) a0);
    if (!strcmp(op, "ot.layout.tag_to_language"))
        return P(hb_ot_tag_to_language((hb_tag_t) a0));
    if (!strcmp(op, "ot.layout.collect_features"))
        return hb_ot_layout_collect_features(F(a0), (hb_tag_t) a1, NULL, NULL, NULL, S(a2)), 0;
    if (!strcmp(op, "ot.layout.collect_lookups"))
        return hb_ot_layout_collect_lookups(F(a0), (hb_tag_t) a1, NULL, NULL, NULL, S(a2)), 0;

    if (!strcmp(op, "subset.input_create"))
        return P(hb_subset_input_create_or_fail());
    if (!strcmp(op, "subset.input_reference"))
        return P(hb_subset_input_reference(SI(a0)));
    if (!strcmp(op, "subset.input_destroy"))
        return hb_subset_input_destroy(SI(a0)), 0;
    if (!strcmp(op, "subset.input_keep_everything"))
        return hb_subset_input_keep_everything(SI(a0)), 0;
    if (!strcmp(op, "subset.input_unicode_set"))
        return P(hb_set_reference(hb_subset_input_unicode_set(SI(a0))));
    if (!strcmp(op, "subset.input_glyph_set"))
        return P(hb_set_reference(hb_subset_input_glyph_set(SI(a0))));
    if (!strcmp(op, "subset.input_set"))
        return P(hb_set_reference(hb_subset_input_set(SI(a0), (hb_subset_sets_t) a1)));
    if (!strcmp(op, "subset.input_old_to_new_map"))
        return P(hb_map_reference(hb_subset_input_old_to_new_glyph_mapping(SI(a0))));
    if (!strcmp(op, "subset.input_flags"))
        return hb_subset_input_get_flags(SI(a0));
    if (!strcmp(op, "subset.input_set_flags"))
        return hb_subset_input_set_flags(SI(a0), (unsigned) a1), 0;
    if (!strcmp(op, "subset.input_pin_all_axes"))
        return hb_subset_input_pin_all_axes_to_default(SI(a0), F(a1));
    if (!strcmp(op, "subset.input_pin_axis_default"))
        return hb_subset_input_pin_axis_to_default(SI(a0), F(a1), (hb_tag_t) a2);
    if (!strcmp(op, "subset.input_pin_axis_location"))
        return hb_subset_input_pin_axis_location(SI(a0), F(a1), (hb_tag_t) a2, f32(a3));
    if (!strcmp(op, "subset.plan_create"))
        return P(hb_subset_plan_create_or_fail(F(a0), SI(a1)));
    if (!strcmp(op, "subset.plan_reference"))
        return P(hb_subset_plan_reference(SP(a0)));
    if (!strcmp(op, "subset.plan_destroy"))
        return hb_subset_plan_destroy(SP(a0)), 0;
    if (!strcmp(op, "subset.plan_execute"))
        return P(hb_subset_plan_execute_or_fail(SP(a0)));
    if (!strcmp(op, "subset.plan_old_to_new"))
        return P(hb_map_reference(hb_subset_plan_old_to_new_glyph_mapping(SP(a0))));
    if (!strcmp(op, "subset.plan_new_to_old"))
        return P(hb_map_reference(hb_subset_plan_new_to_old_glyph_mapping(SP(a0))));
    if (!strcmp(op, "subset.plan_unicode_to_old"))
        return P(hb_map_reference(hb_subset_plan_unicode_to_old_glyph_mapping(SP(a0))));
    if (!strcmp(op, "subset.preprocess"))
        return P(hb_subset_preprocess(F(a0)));
    if (!strcmp(op, "subset.or_fail"))
        return P(hb_subset_or_fail(F(a0), SI(a1)));

    return 0;
}

/* ==================== buffer dispatcher ==================== */

uint32_t hb_kmp_call_buffer(const char *op,
                            hb_kmp_word_t a0, hb_kmp_word_t a1,
                            hb_kmp_word_t a2, hb_kmp_word_t a3,
                            hb_kmp_word_t a4,
                            void *out, uint32_t capacity)
{
    writer_t w = { (uint8_t *) out, capacity, 0 };
    (void) a4;

    if (!strcmp(op, "set.previous")) {
        hb_codepoint_t codepoint = (hb_codepoint_t) a1;
        if (!hb_set_previous(S(a0), &codepoint)) return 0;
        w_u32(&w, codepoint);
        return w.len;
    }
    if (!strcmp(op, "font.var_coords_normalized")) {
        unsigned count = 0;
        const int *coords = hb_font_get_var_coords_normalized(FT(a0), &count);
        for (unsigned i = 0; coords && i < count; i++) w_i32(&w, coords[i]);
        return w.len;
    }
    if (!strcmp(op, "font.var_coords_design")) {
        unsigned count = 0;
        const float *coords = hb_font_get_var_coords_design(FT(a0), &count);
        for (unsigned i = 0; coords && i < count; i++) w_f32(&w, coords[i]);
        return w.len;
    }
    if (!strcmp(op, "font.synthetic_bold")) {
        float x = 0, y = 0;
        hb_bool_t in_place = 0;
        hb_font_get_synthetic_bold(FT(a0), &x, &y, &in_place);
        w_f32(&w, x); w_f32(&w, y); w_u32(&w, in_place);
        return w.len;
    }
    if (!strcmp(op, "font.synthetic_slant")) {
        w_f32(&w, hb_font_get_synthetic_slant(FT(a0)));
        return w.len;
    }
    if (!strcmp(op, "font.glyph_h_origin") || !strcmp(op, "font.glyph_v_origin")) {
        hb_position_t x = 0, y = 0;
        hb_bool_t ok = !strcmp(op, "font.glyph_h_origin")
            ? hb_font_get_glyph_h_origin(FT(a0), (hb_codepoint_t) a1, &x, &y)
            : hb_font_get_glyph_v_origin(FT(a0), (hb_codepoint_t) a1, &x, &y);
        w_u32(&w, ok); w_i32(&w, x); w_i32(&w, y);
        return w.len;
    }
    if (!strcmp(op, "font.extents_for_direction")) {
        hb_font_extents_t e = {0, 0, 0};
        hb_font_get_extents_for_direction(FT(a0), (hb_direction_t) a1, &e);
        w_i32(&w, e.ascender); w_i32(&w, e.descender); w_i32(&w, e.line_gap);
        return w.len;
    }
    if (!strcmp(op, "ot.metrics.position") || !strcmp(op, "ot.metrics.position_fallback")) {
        hb_position_t position = 0;
        hb_bool_t ok;
        if (!strcmp(op, "ot.metrics.position"))
            ok = hb_ot_metrics_get_position(FT(a0), (hb_ot_metrics_tag_t) a1, &position);
        else {
            hb_ot_metrics_get_position_with_fallback(FT(a0), (hb_ot_metrics_tag_t) a1, &position);
            ok = 1;
        }
        w_u32(&w, ok); w_i32(&w, position);
        return w.len;
    }
    if (!strcmp(op, "ot.name.utf16") || !strcmp(op, "ot.name.utf32")) {
        unsigned minimum = (unsigned) a3;
        if (!strcmp(op, "ot.name.utf16")) {
            unsigned needed = hb_ot_name_get_utf16(F(a0), (hb_ot_name_id_t) a1, L(a2), NULL, NULL);
            if (!needed) return 0;
            unsigned capacity = needed + 1 > minimum ? needed + 1 : minimum;
            uint16_t *buf = (uint16_t *) calloc(capacity, sizeof(uint16_t));
            if (!buf) return 0;
            unsigned size = capacity;
            hb_ot_name_get_utf16(F(a0), (hb_ot_name_id_t) a1, L(a2), &size, buf);
            for (unsigned i = 0; i < size; i++) w_u32(&w, buf[i]);
            free(buf);
        } else {
            unsigned needed = hb_ot_name_get_utf32(F(a0), (hb_ot_name_id_t) a1, L(a2), NULL, NULL);
            if (!needed) return 0;
            unsigned capacity = needed + 1 > minimum ? needed + 1 : minimum;
            uint32_t *buf = (uint32_t *) calloc(capacity, sizeof(uint32_t));
            if (!buf) return 0;
            unsigned size = capacity;
            hb_ot_name_get_utf32(F(a0), (hb_ot_name_id_t) a1, L(a2), &size, buf);
            for (unsigned i = 0; i < size; i++) w_u32(&w, buf[i]);
            free(buf);
        }
        return w.len;
    }
    if (!strcmp(op, "ot.layout.baseline")) {
        hb_position_t coord = 0;
        if (!hb_ot_layout_get_baseline(FT(a0), (hb_ot_layout_baseline_tag_t) a1, (hb_direction_t) a2, (hb_tag_t) a3, (hb_tag_t) a4, &coord)) return 0;
        w_i32(&w, coord);
        return w.len;
    }
    if (!strcmp(op, "font.glyph_extents_for_direction") || !strcmp(op, "font.extents_for_direction")) {
        /* Not used: scalar entry points write into caller buffers. */
        return 0;
    }
    if (!strcmp(op, "font.glyph_name")) {
        unsigned size = (unsigned) a2;
        char *buf = (char *) calloc(size ? size : 1, 1);
        if (!buf) return 0;
        hb_font_get_glyph_name(FT(a0), (hb_codepoint_t) a1, buf, size);
        w_raw(&w, buf, (uint32_t) strlen(buf));
        free(buf);
        return w.len;
    }

    if (!strcmp(op, "ot.name.entries")) {
        unsigned count = 0;
        const hb_ot_name_entry_t *entries = hb_ot_name_list_names(F(a0), &count);
        for (unsigned i = 0; i < count; i++) {
            w_u32(&w, entries[i].name_id);
            w_u32(&w, 0);
            w_u64(&w, (uint64_t) P(entries[i].language));
        }
        return w.len;
    }
    if (!strcmp(op, "ot.var.axis_infos")) {
        unsigned count = hb_ot_var_get_axis_infos(F(a0), 0, NULL, NULL);
        hb_ot_var_axis_info_t *infos = (hb_ot_var_axis_info_t *) calloc(count ? count : 1, sizeof(*infos));
        if (!infos) return 0;
        hb_ot_var_get_axis_infos(F(a0), 0, &count, infos);
        for (unsigned i = 0; i < count; i++) {
            w_u32(&w, infos[i].axis_index);
            w_u32(&w, infos[i].tag);
            w_u32(&w, infos[i].name_id);
            w_u32(&w, infos[i].flags);
            w_f32(&w, infos[i].min_value);
            w_f32(&w, infos[i].default_value);
            w_f32(&w, infos[i].max_value);
        }
        free(infos);
        return w.len;
    }
    if (!strcmp(op, "ot.var.find_axis")) {
        hb_ot_var_axis_info_t info;
        if (!hb_ot_var_find_axis_info(F(a0), (hb_tag_t) a1, &info)) return 0;
        w_u32(&w, info.axis_index); w_u32(&w, info.tag); w_u32(&w, info.name_id); w_u32(&w, info.flags);
        w_f32(&w, info.min_value); w_f32(&w, info.default_value); w_f32(&w, info.max_value);
        return w.len;
    }
    if (!strcmp(op, "ot.var.named_instance_coords")) {
        unsigned count = hb_ot_var_named_instance_get_design_coords(F(a0), (unsigned) a1, NULL, NULL);
        float *coords = (float *) calloc(count ? count : 1, sizeof(float));
        if (!coords) return 0;
        hb_ot_var_named_instance_get_design_coords(F(a0), (unsigned) a1, &count, coords);
        for (unsigned i = 0; i < count; i++) w_f32(&w, coords[i]);
        free(coords);
        return w.len;
    }

    if (!strcmp(op, "ot.color.palette_colors")) {
        unsigned count = hb_ot_color_palette_get_colors(F(a0), (unsigned) a1, 0, NULL, NULL);
        hb_color_t *colors = (hb_color_t *) calloc(count ? count : 1, sizeof(hb_color_t));
        if (!colors) return 0;
        hb_ot_color_palette_get_colors(F(a0), (unsigned) a1, 0, &count, colors);
        for (unsigned i = 0; i < count; i++) w_u32(&w, (uint32_t) colors[i]);
        free(colors);
        return w.len;
    }
    if (!strcmp(op, "ot.color.glyph_layers")) {
        unsigned count = hb_ot_color_glyph_get_layers(F(a0), (hb_codepoint_t) a1, 0, NULL, NULL);
        hb_ot_color_layer_t *layers = (hb_ot_color_layer_t *) calloc(count ? count : 1, sizeof(*layers));
        if (!layers) return 0;
        hb_ot_color_glyph_get_layers(F(a0), (hb_codepoint_t) a1, 0, &count, layers);
        for (unsigned i = 0; i < count; i++) { w_u32(&w, layers[i].glyph); w_u32(&w, layers[i].color_index); }
        free(layers);
        return w.len;
    }
    if (!strcmp(op, "ot.color.svg_document_index")) {
        unsigned index = 0;
        if (!hb_ot_color_glyph_get_svg_document_index(F(a0), (hb_codepoint_t) a1, &index)) return 0;
        w_u32(&w, index);
        return w.len;
    }
    if (!strcmp(op, "ot.color.svg_document_glyph_range")) {
        hb_codepoint_t start = 0, end = 0;
        if (!hb_ot_color_get_svg_document_glyph_range(F(a0), (unsigned) a1, &start, &end)) return 0;
        w_u32(&w, start); w_u32(&w, end);
        return w.len;
    }

    if (!strcmp(op, "ot.math.kernings")) {
        unsigned count = hb_ot_math_get_glyph_kernings(FT(a0), (hb_codepoint_t) a1, (hb_ot_math_kern_t) a2, 0, NULL, NULL);
        hb_ot_math_kern_entry_t *entries = (hb_ot_math_kern_entry_t *) calloc(count ? count : 1, sizeof(*entries));
        if (!entries) return 0;
        hb_ot_math_get_glyph_kernings(FT(a0), (hb_codepoint_t) a1, (hb_ot_math_kern_t) a2, 0, &count, entries);
        for (unsigned i = 0; i < count; i++) { w_i32(&w, entries[i].max_correction_height); w_i32(&w, entries[i].kern_value); }
        free(entries);
        return w.len;
    }
    if (!strcmp(op, "ot.math.variants")) {
        unsigned count = hb_ot_math_get_glyph_variants(FT(a0), (hb_codepoint_t) a1, (hb_direction_t) a2, 0, NULL, NULL);
        hb_ot_math_glyph_variant_t *variants = (hb_ot_math_glyph_variant_t *) calloc(count ? count : 1, sizeof(*variants));
        if (!variants) return 0;
        hb_ot_math_get_glyph_variants(FT(a0), (hb_codepoint_t) a1, (hb_direction_t) a2, 0, &count, variants);
        for (unsigned i = 0; i < count; i++) { w_u32(&w, variants[i].glyph); w_i32(&w, variants[i].advance); }
        free(variants);
        return w.len;
    }
    if (!strcmp(op, "ot.math.assembly")) {
        unsigned count = hb_ot_math_get_glyph_assembly(FT(a0), (hb_codepoint_t) a1, (hb_direction_t) a2, 0, NULL, NULL, NULL);
        hb_position_t italics = 0;
        hb_ot_math_glyph_part_t *parts = (hb_ot_math_glyph_part_t *) calloc(count ? count : 1, sizeof(*parts));
        if (!parts) return 0;
        hb_ot_math_get_glyph_assembly(FT(a0), (hb_codepoint_t) a1, (hb_direction_t) a2, 0, &count, parts, &italics);
        w_i32(&w, italics);
        for (unsigned i = 0; i < count; i++) {
            w_u32(&w, parts[i].glyph);
            w_i32(&w, parts[i].start_connector_length);
            w_i32(&w, parts[i].end_connector_length);
            w_i32(&w, parts[i].full_advance);
            w_u32(&w, parts[i].flags);
        }
        free(parts);
        return w.len;
    }

    if (!strcmp(op, "ot.aat.feature_types")) {
        unsigned count = hb_aat_layout_get_feature_types(F(a0), 0, NULL, NULL);
        hb_aat_layout_feature_type_t *types = (hb_aat_layout_feature_type_t *) calloc(count ? count : 1, sizeof(*types));
        if (!types) return 0;
        hb_aat_layout_get_feature_types(F(a0), 0, &count, types);
        for (unsigned i = 0; i < count; i++) w_u32(&w, (uint32_t) types[i]);
        free(types);
        return w.len;
    }
    if (!strcmp(op, "ot.aat.selectors")) {
        unsigned default_index = 0;
        unsigned count = hb_aat_layout_feature_type_get_selector_infos(F(a0), (hb_aat_layout_feature_type_t) a1, 0, NULL, NULL, &default_index);
        hb_aat_layout_feature_selector_info_t *selectors = (hb_aat_layout_feature_selector_info_t *) calloc(count ? count : 1, sizeof(*selectors));
        if (!selectors) return 0;
        hb_aat_layout_feature_type_get_selector_infos(F(a0), (hb_aat_layout_feature_type_t) a1, 0, &count, selectors, &default_index);
        w_u32(&w, default_index);
        for (unsigned i = 0; i < count; i++) {
            w_u32(&w, selectors[i].name_id);
            w_u32(&w, (uint32_t) selectors[i].enable);
            w_u32(&w, (uint32_t) selectors[i].disable);
        }
        free(selectors);
        return w.len;
    }

    if (!strcmp(op, "ot.layout.script_tags")) {
        unsigned count = hb_ot_layout_table_get_script_tags(F(a0), (hb_tag_t) a1, 0, NULL, NULL);
        hb_tag_t *tags = (hb_tag_t *) calloc(count ? count : 1, sizeof(hb_tag_t));
        if (!tags) return 0;
        hb_ot_layout_table_get_script_tags(F(a0), (hb_tag_t) a1, 0, &count, tags);
        for (unsigned i = 0; i < count; i++) w_u32(&w, tags[i]);
        free(tags);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.feature_tags")) {
        unsigned count = hb_ot_layout_table_get_feature_tags(F(a0), (hb_tag_t) a1, 0, NULL, NULL);
        hb_tag_t *tags = (hb_tag_t *) calloc(count ? count : 1, sizeof(hb_tag_t));
        if (!tags) return 0;
        hb_ot_layout_table_get_feature_tags(F(a0), (hb_tag_t) a1, 0, &count, tags);
        for (unsigned i = 0; i < count; i++) w_u32(&w, tags[i]);
        free(tags);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.language_tags")) {
        unsigned count = hb_ot_layout_script_get_language_tags(F(a0), (hb_tag_t) a1, (unsigned) a2, 0, NULL, NULL);
        hb_tag_t *tags = (hb_tag_t *) calloc(count ? count : 1, sizeof(hb_tag_t));
        if (!tags) return 0;
        hb_ot_layout_script_get_language_tags(F(a0), (hb_tag_t) a1, (unsigned) a2, 0, &count, tags);
        for (unsigned i = 0; i < count; i++) w_u32(&w, tags[i]);
        free(tags);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.feature_indexes")) {
        unsigned count = hb_ot_layout_language_get_feature_indexes(F(a0), (hb_tag_t) a1, (unsigned) a2, (unsigned) a3, 0, NULL, NULL);
        unsigned *values = (unsigned *) calloc(count ? count : 1, sizeof(unsigned));
        if (!values) return 0;
        hb_ot_layout_language_get_feature_indexes(F(a0), (hb_tag_t) a1, (unsigned) a2, (unsigned) a3, 0, &count, values);
        for (unsigned i = 0; i < count; i++) w_u32(&w, values[i]);
        free(values);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.feature_lookups") || !strcmp(op, "ot.layout.feature_variations_lookups")) {
        unsigned count;
        unsigned *values;
        if (!strcmp(op, "ot.layout.feature_lookups")) {
            count = hb_ot_layout_feature_get_lookups(F(a0), (hb_tag_t) a1, (unsigned) a2, 0, NULL, NULL);
            values = (unsigned *) calloc(count ? count : 1, sizeof(unsigned));
            if (!values) return 0;
            hb_ot_layout_feature_get_lookups(F(a0), (hb_tag_t) a1, (unsigned) a2, 0, &count, values);
        } else {
            count = hb_ot_layout_feature_with_variations_get_lookups(F(a0), (hb_tag_t) a1, (unsigned) a2, (unsigned) a3, 0, NULL, NULL);
            values = (unsigned *) calloc(count ? count : 1, sizeof(unsigned));
            if (!values) return 0;
            hb_ot_layout_feature_with_variations_get_lookups(F(a0), (hb_tag_t) a1, (unsigned) a2, (unsigned) a3, 0, &count, values);
        }
        for (unsigned i = 0; i < count; i++) w_u32(&w, values[i]);
        free(values);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.lookup_alternates")) {
        unsigned count = hb_ot_layout_lookup_get_glyph_alternates(F(a0), (unsigned) a1, (hb_codepoint_t) a2, 0, NULL, NULL);
        hb_codepoint_t *values = (hb_codepoint_t *) calloc(count ? count : 1, sizeof(hb_codepoint_t));
        if (!values) return 0;
        hb_ot_layout_lookup_get_glyph_alternates(F(a0), (unsigned) a1, (hb_codepoint_t) a2, 0, &count, values);
        for (unsigned i = 0; i < count; i++) w_u32(&w, values[i]);
        free(values);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.attach_points")) {
        unsigned count = hb_ot_layout_get_attach_points(F(a0), (hb_codepoint_t) a1, 0, NULL, NULL);
        unsigned *points = (unsigned *) calloc(count ? count : 1, sizeof(unsigned));
        if (!points) return 0;
        hb_ot_layout_get_attach_points(F(a0), (hb_codepoint_t) a1, 0, &count, points);
        for (unsigned i = 0; i < count; i++) w_u32(&w, points[i]);
        free(points);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.ligature_carets")) {
        unsigned count = hb_ot_layout_get_ligature_carets(FT(a0), (hb_direction_t) a1, (hb_codepoint_t) a2, 0, NULL, NULL);
        hb_position_t *values = (hb_position_t *) calloc(count ? count : 1, sizeof(hb_position_t));
        if (!values) return 0;
        hb_ot_layout_get_ligature_carets(FT(a0), (hb_direction_t) a1, (hb_codepoint_t) a2, 0, &count, values);
        for (unsigned i = 0; i < count; i++) w_i32(&w, values[i]);
        free(values);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.size_params")) {
        unsigned design_size = 0, subfamily_id = 0, range_start = 0, range_end = 0;
        hb_ot_name_id_t subfamily_name_id = 0;
        if (!hb_ot_layout_get_size_params(F(a0), &design_size, &subfamily_id, &subfamily_name_id, &range_start, &range_end)) return 0;
        w_u32(&w, design_size); w_u32(&w, subfamily_id); w_u32(&w, subfamily_name_id);
        w_u32(&w, range_start); w_u32(&w, range_end);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.feature_name_ids")) {
        hb_ot_name_id_t label = 0, tooltip = 0, sample = 0, first = 0;
        unsigned count = 0;
        if (!hb_ot_layout_feature_get_name_ids(F(a0), (hb_tag_t) a1, (unsigned) a2, &label, &tooltip, &sample, &count, &first)) return 0;
        w_u32(&w, label); w_u32(&w, tooltip); w_u32(&w, sample); w_u32(&w, count); w_u32(&w, first);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.feature_characters")) {
        unsigned count = hb_ot_layout_feature_get_characters(F(a0), (hb_tag_t) a1, (unsigned) a2, 0, NULL, NULL);
        hb_codepoint_t *values = (hb_codepoint_t *) calloc(count ? count : 1, sizeof(hb_codepoint_t));
        if (!values) return 0;
        hb_ot_layout_feature_get_characters(F(a0), (hb_tag_t) a1, (unsigned) a2, 0, &count, values);
        for (unsigned i = 0; i < count; i++) w_u32(&w, values[i]);
        free(values);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.extender_glyphs")) {
        unsigned count = hb_ot_layout_get_extender_glyphs(F(a0), (hb_script_t) a1, L(a2), 0, NULL, NULL);
        hb_codepoint_t *values = (hb_codepoint_t *) calloc(count ? count : 1, sizeof(hb_codepoint_t));
        if (!values) return 0;
        hb_ot_layout_get_extender_glyphs(F(a0), (hb_script_t) a1, L(a2), 0, &count, values);
        for (unsigned i = 0; i < count; i++) w_u32(&w, values[i]);
        free(values);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.font_extents")) {
        hb_font_extents_t extents;
        if (!hb_ot_layout_get_font_extents(FT(a0), (hb_direction_t) a1, (hb_tag_t) a2, (hb_tag_t) a3, &extents)) return 0;
        w_i32(&w, extents.ascender); w_i32(&w, extents.descender); w_i32(&w, extents.line_gap);
        return w.len;
    }

    if (!strcmp(op, "font.paint_glyph")) {
        paint_ctx_t ctx = { { (uint8_t *) out, capacity, 0 }, create_draw_funcs() };
        hb_paint_funcs_t *funcs = hb_paint_funcs_create();
        hb_paint_funcs_set_push_transform_func(funcs, paint_push_transform, NULL, NULL);
        hb_paint_funcs_set_pop_transform_func(funcs, paint_pop_transform, NULL, NULL);
        hb_paint_funcs_set_color_glyph_func(funcs, paint_color_glyph, NULL, NULL);
        hb_paint_funcs_set_fill_glyph_func(funcs, paint_fill_glyph, NULL, NULL);
        hb_paint_funcs_set_push_clip_glyph_func(funcs, paint_push_clip_glyph, NULL, NULL);
        hb_paint_funcs_set_push_clip_rectangle_func(funcs, paint_push_clip_rectangle, NULL, NULL);
        hb_paint_funcs_set_push_clip_path_start_func(funcs, paint_push_clip_path_start, NULL, NULL);
        hb_paint_funcs_set_push_clip_path_end_func(funcs, paint_push_clip_path_end, NULL, NULL);
        hb_paint_funcs_set_pop_clip_func(funcs, paint_pop_clip, NULL, NULL);
        hb_paint_funcs_set_color_func(funcs, paint_color, NULL, NULL);
        hb_paint_funcs_set_linear_gradient_func(funcs, paint_linear_gradient, NULL, NULL);
        hb_paint_funcs_set_radial_gradient_func(funcs, paint_radial_gradient, NULL, NULL);
        hb_paint_funcs_set_sweep_gradient_func(funcs, paint_sweep_gradient, NULL, NULL);
        hb_paint_funcs_set_push_group_func(funcs, paint_push_group, NULL, NULL);
        hb_paint_funcs_set_push_group_for_func(funcs, paint_push_group_for, NULL, NULL);
        hb_paint_funcs_set_pop_group_func(funcs, paint_pop_group, NULL, NULL);
        hb_paint_funcs_set_image_func(funcs, paint_image, NULL, NULL);
        hb_paint_funcs_make_immutable(funcs);
        hb_font_paint_glyph(FT(a0), (hb_codepoint_t) a1, funcs, &ctx, (unsigned) a2, (hb_color_t) a3);
        hb_paint_funcs_destroy(funcs);
        hb_draw_funcs_destroy(ctx.clip_draw);
        return ctx.w.len;
    }
    if (!strcmp(op, "font.draw_path")) {
        hb_draw_funcs_t *funcs = create_draw_funcs();
        hb_font_draw_glyph_or_fail(FT(a0), (hb_codepoint_t) a1, funcs, &w);
        hb_draw_funcs_destroy(funcs);
        return w.len;
    }
    if (!strcmp(op, "font.advance_for_direction") || !strcmp(op, "font.origin_for_direction")) {
        hb_position_t x = 0, y = 0;
        if (!strcmp(op, "font.advance_for_direction"))
            hb_font_get_glyph_advance_for_direction(FT(a0), (hb_codepoint_t) a1, (hb_direction_t) a2, &x, &y);
        else
            hb_font_get_glyph_origin_for_direction(FT(a0), (hb_codepoint_t) a1, (hb_direction_t) a2, &x, &y);
        w_i32(&w, x); w_i32(&w, y);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.find_script")) {
        unsigned index = 0;
        if (!hb_ot_layout_table_find_script(F(a0), (hb_tag_t) a1, (hb_tag_t) a2, &index)) return 0;
        w_u32(&w, index);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.required_feature")) {
        unsigned index = 0;
        hb_tag_t tag = 0;
        if (!hb_ot_layout_language_get_required_feature(F(a0), (hb_tag_t) a1, (unsigned) a2, (unsigned) a3, &index, &tag)) return 0;
        w_u32(&w, index); w_u32(&w, tag);
        return w.len;
    }
    if (!strcmp(op, "ot.layout.find_feature")) {
        unsigned index = 0;
        if (!hb_ot_layout_language_find_feature(F(a0), (hb_tag_t) a1, (unsigned) a2, (unsigned) a3, (hb_tag_t) a4, &index)) return 0;
        w_u32(&w, index);
        return w.len;
    }
    if (!strcmp(op, "ot.shape.feature_tags")) {
        unsigned count = hb_ot_shape_plan_get_feature_tags(SH(a0), 0, NULL, NULL);
        hb_tag_t *tags = (hb_tag_t *) calloc(count ? count : 1, sizeof(hb_tag_t));
        if (!tags) return 0;
        hb_ot_shape_plan_get_feature_tags(SH(a0), 0, &count, tags);
        for (unsigned i = 0; i < count; i++) w_u32(&w, tags[i]);
        free(tags);
        return w.len;
    }

    return 0;
}

/* ==================== string dispatcher ==================== */

char *hb_kmp_call_string(const char *op,
                         hb_kmp_word_t a0, hb_kmp_word_t a1,
                         hb_kmp_word_t a2, hb_kmp_word_t a3,
                         hb_kmp_word_t a4)
{
    (void) a3; (void) a4;
    if (!strcmp(op, "ot.name.utf8")) {
        unsigned needed = hb_ot_name_get_utf8(F(a0), (hb_ot_name_id_t) a1, L(a2), NULL, NULL);
        char *buf = (char *) malloc((size_t) needed + 1);
        if (!buf) return NULL;
        unsigned size = needed + 1;
        hb_ot_name_get_utf8(F(a0), (hb_ot_name_id_t) a1, L(a2), &size, buf);
        buf[size] = 0;
        return buf;
    }
    if (!strcmp(op, "common.direction_to_string")) {
        return dup_cstr(hb_direction_to_string((hb_direction_t) a0));
    }
    if (!strcmp(op, "subset.axis_range_to_string")) {
        char buf[128] = {0};
        hb_subset_axis_range_to_string(SI(a0), (hb_tag_t) a1, buf, sizeof(buf));
        return dup_cstr(buf);
    }
    if (!strcmp(op, "ot.layout.tag_to_language_string")) {
        return dup_cstr(hb_language_to_string(hb_ot_tag_to_language((hb_tag_t) a0)));
    }
    return NULL;
}
