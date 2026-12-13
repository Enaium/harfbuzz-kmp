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

#include <jni.h>

#include "hb_kmp_api.h"

#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>

namespace {

inline hb_kmp_handle_t H(jlong value) { return (hb_kmp_handle_t) (uintptr_t) value; }
inline jlong J(hb_kmp_handle_t value) { return (jlong) (uintptr_t) value; }

std::string jstring_to_string(JNIEnv *env, jstring value)
{
    if (!value) return {};
    const char *chars = env->GetStringUTFChars(value, nullptr);
    if (!chars) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

jstring string_to_jstring(JNIEnv *env, const char *value)
{
    return value ? env->NewStringUTF(value) : nullptr;
}

jstring take_string(JNIEnv *env, char *value)
{
    if (!value) return nullptr;
    jstring result = env->NewStringUTF(value);
    hb_kmp_free_string(value);
    return result;
}

std::string join_shapers(JNIEnv *env, jobjectArray array)
{
    if (!array) return {};
    jsize count = env->GetArrayLength(array);
    std::string result;
    for (jsize i = 0; i < count; i++) {
        auto element = (jstring) env->GetObjectArrayElement(array, i);
        std::string value = jstring_to_string(env, element);
        env->DeleteLocalRef(element);
        if (value.empty()) continue;
        if (!result.empty()) result.push_back(',');
        result += value;
    }
    return result;
}

jobjectArray make_string_array(JNIEnv *env, const std::vector<std::string> &values)
{
    jclass string_class = env->FindClass("java/lang/String");
    jobjectArray result = env->NewObjectArray((jsize) values.size(), string_class, nullptr);
    for (jsize i = 0; i < (jsize) values.size(); i++) {
        jstring value = env->NewStringUTF(values[(size_t) i].c_str());
        env->SetObjectArrayElement(result, i, value);
        env->DeleteLocalRef(value);
    }
    return result;
}

} // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_versionString(JNIEnv *env, jobject)
{
    return take_string(env, hb_kmp_version_string());
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_versionAtLeast(JNIEnv *, jobject, jint major, jint minor, jint micro)
{
    return (jboolean) hb_kmp_version_atleast(major, minor, micro);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_tagFromString(JNIEnv *env, jobject, jstring value)
{
    std::string text = jstring_to_string(env, value);
    return (jint) hb_kmp_tag_from_string(text.c_str());
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_tagToString(JNIEnv *env, jobject, jint tag)
{
    return take_string(env, hb_kmp_tag_to_string((hb_kmp_tag_t) tag));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_languageFromString(JNIEnv *env, jobject, jstring value)
{
    std::string text = jstring_to_string(env, value);
    return J(hb_kmp_language_from_string(text.c_str()));
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_languageToString(JNIEnv *env, jobject, jlong language)
{
    return take_string(env, hb_kmp_language_to_string(H(language)));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_scriptFromString(JNIEnv *env, jobject, jstring value)
{
    std::string text = jstring_to_string(env, value);
    return (jint) hb_kmp_script_from_string(text.c_str());
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_scriptToString(JNIEnv *env, jobject, jint script)
{
    return take_string(env, hb_kmp_script_to_string((hb_kmp_tag_t) script));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_scriptHorizontalDirection(JNIEnv *, jobject, jint script)
{
    return (jint) hb_kmp_script_get_horizontal_direction((hb_kmp_tag_t) script);
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_featureFromString(JNIEnv *env, jobject, jstring value)
{
    std::string text = jstring_to_string(env, value);
    int32_t out[4] = {0, 0, 0, 0};
    if (!hb_kmp_feature_from_string(text.c_str(), out)) return nullptr;
    jintArray result = env->NewIntArray(4);
    env->SetIntArrayRegion(result, 0, 4, (const jint *) out);
    return result;
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_featureToString(JNIEnv *env, jobject, jint tag, jint value, jint start,
                                            jint end)
{
    return take_string(env, hb_kmp_feature_to_string((hb_kmp_tag_t) tag, (uint32_t) value,
                                                     (uint32_t) start, (uint32_t) end));
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_variationFromString(JNIEnv *env, jobject, jstring value)
{
    std::string text = jstring_to_string(env, value);
    uint32_t tag = 0;
    float variation = 0;
    if (!hb_kmp_variation_from_string(text.c_str(), &tag, &variation)) return nullptr;
    int32_t out[2] = {(int32_t) tag, (int32_t) 0};
    memcpy(&out[1], &variation, sizeof(float));
    jintArray result = env->NewIntArray(2);
    env->SetIntArrayRegion(result, 0, 2, (const jint *) out);
    return result;
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_variationToString(JNIEnv *env, jobject, jint tag, jfloat value)
{
    return take_string(env, hb_kmp_variation_to_string((uint32_t) tag, value));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_blobCreate(JNIEnv *env, jobject, jbyteArray bytes)
{
    jsize length = bytes ? env->GetArrayLength(bytes) : 0;
    jbyte *data = bytes ? env->GetByteArrayElements(bytes, nullptr) : nullptr;
    jlong result = J(hb_kmp_blob_create((const uint8_t *) data, length));
    if (data) env->ReleaseByteArrayElements(bytes, data, JNI_ABORT);
    return result;
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_blobCreateFromFile(JNIEnv *env, jobject, jstring path)
{
    std::string text = jstring_to_string(env, path);
    return J(hb_kmp_blob_create_from_file(text.c_str()));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_blobReference(JNIEnv *, jobject, jlong blob)
{
    return J(hb_kmp_blob_reference(H(blob)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_blobDestroy(JNIEnv *, jobject, jlong blob)
{
    hb_kmp_blob_destroy(H(blob));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_blobLength(JNIEnv *, jobject, jlong blob)
{
    return hb_kmp_blob_length(H(blob));
}

JNIEXPORT jbyteArray JNICALL
Java_cn_enaium_harfbuzz_Jni_blobData(JNIEnv *env, jobject, jlong blob)
{
    int length = hb_kmp_blob_length(H(blob));
    jbyteArray result = env->NewByteArray(length);
    if (length > 0) {
        jbyte *data = env->GetByteArrayElements(result, nullptr);
        hb_kmp_blob_data(H(blob), (uint8_t *) data, length);
        env->ReleaseByteArrayElements(result, data, 0);
    }
    return result;
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_blobSubBlob(JNIEnv *, jobject, jlong blob, jint offset, jint length)
{
    return J(hb_kmp_blob_sub_blob(H(blob), (uint32_t) offset, (uint32_t) length));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_faceCreate(JNIEnv *, jobject, jlong blob, jint index)
{
    return J(hb_kmp_face_create(H(blob), (uint32_t) index));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_faceCreateFromFile(JNIEnv *env, jobject, jstring path, jint index)
{
    std::string text = jstring_to_string(env, path);
    return J(hb_kmp_face_create_from_file(text.c_str(), (uint32_t) index));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_faceReference(JNIEnv *, jobject, jlong face)
{
    return J(hb_kmp_face_reference(H(face)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_faceDestroy(JNIEnv *, jobject, jlong face)
{
    hb_kmp_face_destroy(H(face));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_faceUpem(JNIEnv *, jobject, jlong face)
{
    return hb_kmp_face_upem(H(face));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_faceGlyphCount(JNIEnv *, jobject, jlong face)
{
    return hb_kmp_face_glyph_count(H(face));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_faceIndex(JNIEnv *, jobject, jlong face)
{
    return hb_kmp_face_index(H(face));
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_faceTableTags(JNIEnv *env, jobject, jlong face)
{
    int count = hb_kmp_face_table_tags(H(face), nullptr, 0);
    jintArray result = env->NewIntArray(count);
    if (count > 0) {
        jint *tags = env->GetIntArrayElements(result, nullptr);
        hb_kmp_face_table_tags(H(face), (hb_kmp_tag_t *) tags, count);
        env->ReleaseIntArrayElements(result, tags, 0);
    }
    return result;
}

JNIEXPORT jbyteArray JNICALL
Java_cn_enaium_harfbuzz_Jni_faceTableData(JNIEnv *env, jobject, jlong face, jint tag)
{
    int length = hb_kmp_face_table_data(H(face), (hb_kmp_tag_t) tag, nullptr, 0);
    if (length <= 0) return nullptr;
    jbyteArray result = env->NewByteArray(length);
    jbyte *data = env->GetByteArrayElements(result, nullptr);
    hb_kmp_face_table_data(H(face), (hb_kmp_tag_t) tag, (uint8_t *) data, length);
    env->ReleaseByteArrayElements(result, data, 0);
    return result;
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_faceReferenceBlob(JNIEnv *, jobject, jlong face)
{
    return J(hb_kmp_face_reference_blob(H(face)));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_fontCreate(JNIEnv *, jobject, jlong face)
{
    return J(hb_kmp_font_create(H(face)));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_fontCreateSubFont(JNIEnv *, jobject, jlong parent)
{
    return J(hb_kmp_font_create_sub_font(H(parent)));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_fontReference(JNIEnv *, jobject, jlong font)
{
    return J(hb_kmp_font_reference(H(font)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontDestroy(JNIEnv *, jobject, jlong font)
{
    hb_kmp_font_destroy(H(font));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetFace(JNIEnv *, jobject, jlong font)
{
    return J(hb_kmp_font_get_face(H(font)));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetParent(JNIEnv *, jobject, jlong font)
{
    return J(hb_kmp_font_get_parent(H(font)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontSetParent(JNIEnv *, jobject, jlong font, jlong parent)
{
    hb_kmp_font_set_parent(H(font), H(parent));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontSetScale(JNIEnv *, jobject, jlong font, jint x, jint y)
{
    hb_kmp_font_set_scale(H(font), x, y);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontScaleX(JNIEnv *, jobject, jlong font)
{
    return hb_kmp_font_get_scale_x(H(font));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontScaleY(JNIEnv *, jobject, jlong font)
{
    return hb_kmp_font_get_scale_y(H(font));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontSetPpem(JNIEnv *, jobject, jlong font, jint x, jint y)
{
    hb_kmp_font_set_ppem(H(font), (unsigned) x, (unsigned) y);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontPpemX(JNIEnv *, jobject, jlong font)
{
    return hb_kmp_font_get_ppem_x(H(font));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontPpemY(JNIEnv *, jobject, jlong font)
{
    return hb_kmp_font_get_ppem_y(H(font));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontSetVariations(JNIEnv *env, jobject, jlong font, jintArray packed)
{
    jsize count = packed ? env->GetArrayLength(packed) / 2 : 0;
    jint *values = packed ? env->GetIntArrayElements(packed, nullptr) : nullptr;
    hb_kmp_font_set_variations(H(font), (const int32_t *) values, count);
    if (values) env->ReleaseIntArrayElements(packed, values, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontSetVariation(JNIEnv *, jobject, jlong font, jint tag, jfloat value)
{
    hb_kmp_font_set_variation(H(font), (hb_kmp_tag_t) tag, value);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyph(JNIEnv *, jobject, jlong font, jint unicode,
                                         jint variationSelector)
{
    return hb_kmp_font_get_glyph(H(font), (uint32_t) unicode, (uint32_t) variationSelector);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetNominalGlyph(JNIEnv *, jobject, jlong font, jint unicode)
{
    return hb_kmp_font_get_nominal_glyph(H(font), (uint32_t) unicode);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetVariationGlyph(JNIEnv *, jobject, jlong font, jint unicode,
                                                   jint variationSelector)
{
    return hb_kmp_font_get_variation_glyph(H(font), (uint32_t) unicode, (uint32_t) variationSelector);
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyphName(JNIEnv *env, jobject, jlong font, jint glyph,
                                             jint maxLength)
{
    return take_string(env, hb_kmp_font_get_glyph_name(H(font), (uint32_t) glyph, (unsigned) maxLength));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyphFromName(JNIEnv *env, jobject, jlong font, jstring name)
{
    std::string text = jstring_to_string(env, name);
    return hb_kmp_font_get_glyph_from_name(H(font), text.c_str());
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyphHAdvance(JNIEnv *, jobject, jlong font, jint glyph)
{
    return hb_kmp_font_get_glyph_h_advance(H(font), (uint32_t) glyph);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyphVAdvance(JNIEnv *, jobject, jlong font, jint glyph)
{
    return hb_kmp_font_get_glyph_v_advance(H(font), (uint32_t) glyph);
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyphExtents(JNIEnv *env, jobject, jlong font, jint glyph)
{
    int32_t out[4];
    if (!hb_kmp_font_get_glyph_extents(H(font), (uint32_t) glyph, out)) return nullptr;
    jintArray result = env->NewIntArray(4);
    env->SetIntArrayRegion(result, 0, 4, (const jint *) out);
    return result;
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetExtents(JNIEnv *env, jobject, jlong font)
{
    int32_t out[3];
    if (!hb_kmp_font_get_extents(H(font), out)) return nullptr;
    jintArray result = env->NewIntArray(3);
    env->SetIntArrayRegion(result, 0, 3, (const jint *) out);
    return result;
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyphContourPoint(JNIEnv *env, jobject, jlong font, jint glyph,
                                                     jint pointIndex)
{
    int32_t x = 0, y = 0;
    if (!hb_kmp_font_get_glyph_contour_point(H(font), (uint32_t) glyph, (unsigned) pointIndex, &x, &y))
        return nullptr;
    int32_t out[2] = {x, y};
    jintArray result = env->NewIntArray(2);
    env->SetIntArrayRegion(result, 0, 2, (const jint *) out);
    return result;
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_fontGetGlyphHOrigin(JNIEnv *env, jobject, jlong font, jint glyph)
{
    int32_t x = 0, y = 0;
    if (!hb_kmp_font_get_glyph_h_origin(H(font), (uint32_t) glyph, &x, &y)) return nullptr;
    int32_t out[2] = {x, y};
    jintArray result = env->NewIntArray(2);
    env->SetIntArrayRegion(result, 0, 2, (const jint *) out);
    return result;
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontSetSyntheticBold(JNIEnv *, jobject, jlong font, jfloat x, jfloat y,
                                                  jboolean inPlace)
{
    hb_kmp_font_set_synthetic_bold(H(font), x, y, inPlace);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_fontSetSyntheticSlant(JNIEnv *, jobject, jlong font, jfloat slant)
{
    hb_kmp_font_set_synthetic_slant(H(font), slant);
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferCreate(JNIEnv *, jobject)
{
    return J(hb_kmp_buffer_create());
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferReference(JNIEnv *, jobject, jlong buffer)
{
    return J(hb_kmp_buffer_reference(H(buffer)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferDestroy(JNIEnv *, jobject, jlong buffer)
{
    hb_kmp_buffer_destroy(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferReset(JNIEnv *, jobject, jlong buffer)
{
    hb_kmp_buffer_reset(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferClearContents(JNIEnv *, jobject, jlong buffer)
{
    hb_kmp_buffer_clear_contents(H(buffer));
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferPreAllocate(JNIEnv *, jobject, jlong buffer, jint size)
{
    return (jboolean) hb_kmp_buffer_pre_allocate(H(buffer), size);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferLength(JNIEnv *, jobject, jlong buffer)
{
    return hb_kmp_buffer_get_length(H(buffer));
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferHasPositions(JNIEnv *, jobject, jlong buffer)
{
    return (jboolean) hb_kmp_buffer_has_positions(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferAddUtf8(JNIEnv *env, jobject, jlong buffer, jbyteArray text,
                                           jint offset, jint length)
{
    jsize size = text ? env->GetArrayLength(text) : 0;
    jbyte *data = text ? env->GetByteArrayElements(text, nullptr) : nullptr;
    hb_kmp_buffer_add_utf8(H(buffer), (const char *) data, size, (uint32_t) offset, length);
    if (data) env->ReleaseByteArrayElements(text, data, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferAddUtf16(JNIEnv *env, jobject, jlong buffer, jshortArray text,
                                            jint offset, jint length)
{
    jsize size = text ? env->GetArrayLength(text) : 0;
    jshort *data = text ? env->GetShortArrayElements(text, nullptr) : nullptr;
    hb_kmp_buffer_add_utf16(H(buffer), (const uint16_t *) data, size, (uint32_t) offset, length);
    if (data) env->ReleaseShortArrayElements(text, data, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferAddUtf32(JNIEnv *env, jobject, jlong buffer, jintArray text,
                                            jint offset, jint length)
{
    jsize size = text ? env->GetArrayLength(text) : 0;
    jint *data = text ? env->GetIntArrayElements(text, nullptr) : nullptr;
    hb_kmp_buffer_add_utf32(H(buffer), (const uint32_t *) data, size, (uint32_t) offset, length);
    if (data) env->ReleaseIntArrayElements(text, data, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferAddCodepoints(JNIEnv *env, jobject, jlong buffer, jintArray text,
                                                 jint offset, jint length)
{
    jsize size = text ? env->GetArrayLength(text) : 0;
    jint *data = text ? env->GetIntArrayElements(text, nullptr) : nullptr;
    hb_kmp_buffer_add_codepoints(H(buffer), (const uint32_t *) data, size, (uint32_t) offset, length);
    if (data) env->ReleaseIntArrayElements(text, data, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSetDirection(JNIEnv *, jobject, jlong buffer, jint direction)
{
    hb_kmp_buffer_set_direction(H(buffer), direction);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGetDirection(JNIEnv *, jobject, jlong buffer)
{
    return hb_kmp_buffer_get_direction(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSetScript(JNIEnv *, jobject, jlong buffer, jint script)
{
    hb_kmp_buffer_set_script(H(buffer), (hb_kmp_tag_t) script);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGetScript(JNIEnv *, jobject, jlong buffer)
{
    return (jint) hb_kmp_buffer_get_script(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSetLanguage(JNIEnv *env, jobject, jlong buffer, jstring language)
{
    std::string text = jstring_to_string(env, language);
    hb_kmp_buffer_set_language(H(buffer), text.c_str());
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGetLanguage(JNIEnv *env, jobject, jlong buffer)
{
    char *language = hb_kmp_buffer_get_language(H(buffer));
    if (!language) return nullptr;
    jstring result = env->NewStringUTF(language);
    hb_kmp_free_string(language);
    return result;
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSetClusterLevel(JNIEnv *, jobject, jlong buffer, jint level)
{
    hb_kmp_buffer_set_cluster_level(H(buffer), level);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGetClusterLevel(JNIEnv *, jobject, jlong buffer)
{
    return hb_kmp_buffer_get_cluster_level(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSetFlags(JNIEnv *, jobject, jlong buffer, jint flags)
{
    hb_kmp_buffer_set_flags(H(buffer), flags);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGetFlags(JNIEnv *, jobject, jlong buffer)
{
    return hb_kmp_buffer_get_flags(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSetContentType(JNIEnv *, jobject, jlong buffer, jint contentType)
{
    hb_kmp_buffer_set_content_type(H(buffer), contentType);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGetContentType(JNIEnv *, jobject, jlong buffer)
{
    return hb_kmp_buffer_get_content_type(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSetReplacementCodepoint(JNIEnv *, jobject, jlong buffer, jint cp)
{
    hb_kmp_buffer_set_replacement_codepoint(H(buffer), (uint32_t) cp);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGetReplacementCodepoint(JNIEnv *, jobject, jlong buffer)
{
    return (jint) hb_kmp_buffer_get_replacement_codepoint(H(buffer));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGuessSegmentProperties(JNIEnv *, jobject, jlong buffer)
{
    hb_kmp_buffer_guess_segment_properties(H(buffer));
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGlyphInfos(JNIEnv *env, jobject, jlong buffer)
{
    int count = hb_kmp_buffer_get_length(H(buffer));
    jintArray result = env->NewIntArray(count * 6);
    if (count > 0) {
        jint *data = env->GetIntArrayElements(result, nullptr);
        hb_kmp_buffer_glyph_infos(H(buffer), (int32_t *) data, count);
        env->ReleaseIntArrayElements(result, data, 0);
    }
    return result;
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferGlyphPositions(JNIEnv *env, jobject, jlong buffer)
{
    int count = hb_kmp_buffer_get_length(H(buffer));
    jintArray result = env->NewIntArray(count * 5);
    if (count > 0) {
        jint *data = env->GetIntArrayElements(result, nullptr);
        hb_kmp_buffer_glyph_positions(H(buffer), (int32_t *) data, count);
        env->ReleaseIntArrayElements(result, data, 0);
    }
    return result;
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_bufferSerializeGlyphs(JNIEnv *env, jobject, jlong buffer, jlong font,
                                                   jint start, jint end, jint flags)
{
    return take_string(env, hb_kmp_buffer_serialize_glyphs(H(buffer), H(font),
                                                           (uint32_t) start, (uint32_t) end, flags));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_shape(JNIEnv *env, jobject, jlong font, jlong buffer, jintArray features)
{
    jsize count = features ? env->GetArrayLength(features) / 4 : 0;
    jint *data = features ? env->GetIntArrayElements(features, nullptr) : nullptr;
    hb_kmp_shape(H(font), H(buffer), (const int32_t *) data, count);
    if (data) env->ReleaseIntArrayElements(features, data, JNI_ABORT);
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_shapeFull(JNIEnv *env, jobject, jlong font, jlong buffer,
                                       jintArray features, jobjectArray shapers)
{
    jsize count = features ? env->GetArrayLength(features) / 4 : 0;
    jint *data = features ? env->GetIntArrayElements(features, nullptr) : nullptr;
    std::string shaper_list = join_shapers(env, shapers);
    int ok = hb_kmp_shape_full(H(font), H(buffer), (const int32_t *) data, count,
                               shaper_list.empty() ? nullptr : shaper_list.c_str());
    if (data) env->ReleaseIntArrayElements(features, data, JNI_ABORT);
    return (jboolean) ok;
}

JNIEXPORT jobjectArray JNICALL
Java_cn_enaium_harfbuzz_Jni_shapeListShapers(JNIEnv *env, jobject)
{
    int count = hb_kmp_shape_list_shapers_count();
    std::vector<std::string> values;
    values.reserve((size_t) count);
    for (int i = 0; i < count; i++) {
        char *value = hb_kmp_shape_list_shapers_get(i);
        if (value) {
            values.emplace_back(value);
            hb_kmp_free_string(value);
        }
    }
    return make_string_array(env, values);
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_shapePlanCreate(JNIEnv *env, jobject, jlong face, jint direction,
                                             jint script, jstring language, jintArray features,
                                             jobjectArray shapers, jboolean cached)
{
    std::string languageText = jstring_to_string(env, language);
    jsize count = features ? env->GetArrayLength(features) / 4 : 0;
    jint *data = features ? env->GetIntArrayElements(features, nullptr) : nullptr;
    std::string shaper_list = join_shapers(env, shapers);
    const char *shapers_text = shaper_list.empty() ? nullptr : shaper_list.c_str();
    hb_kmp_handle_t plan = cached
        ? hb_kmp_shape_plan_create_cached(H(face), direction, (hb_kmp_tag_t) script,
                                          languageText.empty() ? nullptr : languageText.c_str(),
                                          (const int32_t *) data, count, shapers_text)
        : hb_kmp_shape_plan_create(H(face), direction, (hb_kmp_tag_t) script,
                                   languageText.empty() ? nullptr : languageText.c_str(),
                                   (const int32_t *) data, count, shapers_text);
    if (data) env->ReleaseIntArrayElements(features, data, JNI_ABORT);
    return J(plan);
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_shapePlanReference(JNIEnv *, jobject, jlong plan)
{
    return J(hb_kmp_shape_plan_reference(H(plan)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_shapePlanDestroy(JNIEnv *, jobject, jlong plan)
{
    hb_kmp_shape_plan_destroy(H(plan));
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_shapePlanExecute(JNIEnv *env, jobject, jlong plan, jlong font,
                                               jlong buffer, jintArray features)
{
    jsize count = features ? env->GetArrayLength(features) / 4 : 0;
    jint *data = features ? env->GetIntArrayElements(features, nullptr) : nullptr;
    int ok = hb_kmp_shape_plan_execute(H(plan), H(font), H(buffer), (const int32_t *) data, count);
    if (data) env->ReleaseIntArrayElements(features, data, JNI_ABORT);
    return (jboolean) ok;
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_shapePlanGetShaper(JNIEnv *env, jobject, jlong plan)
{
    return take_string(env, hb_kmp_shape_plan_get_shaper(H(plan)));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_setCreate(JNIEnv *, jobject)
{
    return J(hb_kmp_set_create());
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_setReference(JNIEnv *, jobject, jlong set)
{
    return J(hb_kmp_set_reference(H(set)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setDestroy(JNIEnv *, jobject, jlong set)
{
    hb_kmp_set_destroy(H(set));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setClear(JNIEnv *, jobject, jlong set)
{
    hb_kmp_set_clear(H(set));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setInvert(JNIEnv *, jobject, jlong set)
{
    hb_kmp_set_invert(H(set));
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_setInverted(JNIEnv *, jobject, jlong set)
{
    return (jboolean) hb_kmp_set_is_inverted(H(set));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setAdd(JNIEnv *, jobject, jlong set, jint codepoint)
{
    hb_kmp_set_add(H(set), (uint32_t) codepoint);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setAddRange(JNIEnv *, jobject, jlong set, jint first, jint last)
{
    hb_kmp_set_add_range(H(set), (uint32_t) first, (uint32_t) last);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setAddSortedArray(JNIEnv *env, jobject, jlong set, jintArray values)
{
    jsize count = values ? env->GetArrayLength(values) : 0;
    jint *data = values ? env->GetIntArrayElements(values, nullptr) : nullptr;
    hb_kmp_set_add_sorted_array(H(set), (const uint32_t *) data, count);
    if (data) env->ReleaseIntArrayElements(values, data, JNI_ABORT);
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_setHas(JNIEnv *, jobject, jlong set, jint codepoint)
{
    return (jboolean) hb_kmp_set_has(H(set), (uint32_t) codepoint);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setDel(JNIEnv *, jobject, jlong set, jint codepoint)
{
    hb_kmp_set_del(H(set), (uint32_t) codepoint);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setDelRange(JNIEnv *, jobject, jlong set, jint first, jint last)
{
    hb_kmp_set_del_range(H(set), (uint32_t) first, (uint32_t) last);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_setPopulation(JNIEnv *, jobject, jlong set)
{
    return hb_kmp_set_get_population(H(set));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_setMin(JNIEnv *, jobject, jlong set)
{
    return (jint) hb_kmp_set_get_min(H(set));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_setMax(JNIEnv *, jobject, jlong set)
{
    return (jint) hb_kmp_set_get_max(H(set));
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_setIsEmpty(JNIEnv *, jobject, jlong set)
{
    return (jboolean) hb_kmp_set_is_empty(H(set));
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_setNext(JNIEnv *, jobject, jlong set, jint codepoint)
{
    uint32_t value = (uint32_t) codepoint;
    return hb_kmp_set_next(H(set), &value) ? (jint) value : -1;
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setUnion(JNIEnv *, jobject, jlong set, jlong other)
{
    hb_kmp_set_union(H(set), H(other));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setIntersect(JNIEnv *, jobject, jlong set, jlong other)
{
    hb_kmp_set_intersect(H(set), H(other));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_setSubtract(JNIEnv *, jobject, jlong set, jlong other)
{
    hb_kmp_set_subtract(H(set), H(other));
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_setIterate(JNIEnv *env, jobject, jlong set)
{
    int count = hb_kmp_set_get_population(H(set));
    jintArray result = env->NewIntArray(count);
    if (count > 0) {
        jint *data = env->GetIntArrayElements(result, nullptr);
        hb_kmp_set_iterate(H(set), (uint32_t *) data, count);
        env->ReleaseIntArrayElements(result, data, 0);
    }
    return result;
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_setEquals(JNIEnv *, jobject, jlong set, jlong other)
{
    return (jboolean) hb_kmp_set_equals(H(set), H(other));
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_mapCreate(JNIEnv *, jobject)
{
    return J(hb_kmp_map_create());
}

JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_mapReference(JNIEnv *, jobject, jlong map)
{
    return J(hb_kmp_map_reference(H(map)));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_mapDestroy(JNIEnv *, jobject, jlong map)
{
    hb_kmp_map_destroy(H(map));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_mapClear(JNIEnv *, jobject, jlong map)
{
    hb_kmp_map_clear(H(map));
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_mapSet(JNIEnv *, jobject, jlong map, jint key, jint value)
{
    hb_kmp_map_set(H(map), (uint32_t) key, (uint32_t) value);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_mapGet(JNIEnv *, jobject, jlong map, jint key)
{
    return (jint) hb_kmp_map_get(H(map), (uint32_t) key);
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_mapHas(JNIEnv *, jobject, jlong map, jint key)
{
    return (jboolean) hb_kmp_map_has(H(map), (uint32_t) key);
}

JNIEXPORT void JNICALL
Java_cn_enaium_harfbuzz_Jni_mapDel(JNIEnv *, jobject, jlong map, jint key)
{
    hb_kmp_map_del(H(map), (uint32_t) key);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_mapPopulation(JNIEnv *, jobject, jlong map)
{
    return hb_kmp_map_get_population(H(map));
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_mapIsEmpty(JNIEnv *, jobject, jlong map)
{
    return (jboolean) hb_kmp_map_is_empty(H(map));
}

JNIEXPORT jboolean JNICALL
Java_cn_enaium_harfbuzz_Jni_mapEquals(JNIEnv *, jobject, jlong map, jlong other)
{
    return (jboolean) hb_kmp_map_equals(H(map), H(other));
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_mapEntries(JNIEnv *env, jobject, jlong map)
{
    int count = hb_kmp_map_get_population(H(map));
    jintArray result = env->NewIntArray(count * 2);
    if (count > 0) {
        jint *data = env->GetIntArrayElements(result, nullptr);
        hb_kmp_map_entries(H(map), (uint32_t *) data, count);
        env->ReleaseIntArrayElements(result, data, 0);
    }
    return result;
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_unicodeScript(JNIEnv *, jobject, jint codepoint)
{
    return (jint) hb_kmp_unicode_script((uint32_t) codepoint);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_unicodeGeneralCategory(JNIEnv *, jobject, jint codepoint)
{
    return hb_kmp_unicode_general_category((uint32_t) codepoint);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_unicodeCombiningClass(JNIEnv *, jobject, jint codepoint)
{
    return hb_kmp_unicode_combining_class((uint32_t) codepoint);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_unicodeMirroring(JNIEnv *, jobject, jint codepoint)
{
    return (jint) hb_kmp_unicode_mirroring((uint32_t) codepoint);
}

JNIEXPORT jint JNICALL
Java_cn_enaium_harfbuzz_Jni_unicodeCompose(JNIEnv *, jobject, jint a, jint b)
{
    uint32_t composed = 0;
    return hb_kmp_unicode_compose((uint32_t) a, (uint32_t) b, &composed) ? (jint) composed : -1;
}

JNIEXPORT jintArray JNICALL
Java_cn_enaium_harfbuzz_Jni_unicodeDecompose(JNIEnv *env, jobject, jint ab)
{
    uint32_t a = 0, b = 0;
    if (!hb_kmp_unicode_decompose((uint32_t) ab, &a, &b)) return nullptr;
    int32_t out[2] = {(int32_t) a, (int32_t) b};
    jintArray result = env->NewIntArray(2);
    env->SetIntArrayRegion(result, 0, 2, (const jint *) out);
    return result;
}


JNIEXPORT jlong JNICALL
Java_cn_enaium_harfbuzz_Jni_call(JNIEnv *env, jobject, jstring op,
                                  jlong a0, jlong a1, jlong a2, jlong a3, jlong a4)
{
    std::string name = jstring_to_string(env, op);
    return (jlong) hb_kmp_call(
        name.c_str(),
        (hb_kmp_word_t) a0, (hb_kmp_word_t) a1, (hb_kmp_word_t) a2,
        (hb_kmp_word_t) a3, (hb_kmp_word_t) a4);
}

JNIEXPORT jbyteArray JNICALL
Java_cn_enaium_harfbuzz_Jni_callBuffer(JNIEnv *env, jobject, jstring op,
                                        jlong a0, jlong a1, jlong a2, jlong a3, jlong a4,
                                        jint capacity)
{
    std::string name = jstring_to_string(env, op);
    std::vector<uint8_t> buffer((size_t) (capacity > 0 ? capacity : 64));
    uint32_t needed = hb_kmp_call_buffer(
        name.c_str(),
        (hb_kmp_word_t) a0, (hb_kmp_word_t) a1, (hb_kmp_word_t) a2,
        (hb_kmp_word_t) a3, (hb_kmp_word_t) a4,
        buffer.data(), (uint32_t) buffer.size());
    if (needed > buffer.size()) {
        buffer.resize(needed);
        needed = hb_kmp_call_buffer(
            name.c_str(),
            (hb_kmp_word_t) a0, (hb_kmp_word_t) a1, (hb_kmp_word_t) a2,
            (hb_kmp_word_t) a3, (hb_kmp_word_t) a4,
            buffer.data(), (uint32_t) buffer.size());
    }
    jbyteArray result = env->NewByteArray((jsize) needed);
    if (needed) {
        env->SetByteArrayRegion(result, 0, (jsize) needed, (const jbyte *) buffer.data());
    }
    return result;
}

JNIEXPORT jstring JNICALL
Java_cn_enaium_harfbuzz_Jni_callString(JNIEnv *env, jobject, jstring op,
                                        jlong a0, jlong a1, jlong a2, jlong a3, jlong a4)
{
    std::string name = jstring_to_string(env, op);
    return take_string(env, hb_kmp_call_string(
        name.c_str(),
        (hb_kmp_word_t) a0, (hb_kmp_word_t) a1, (hb_kmp_word_t) a2,
        (hb_kmp_word_t) a3, (hb_kmp_word_t) a4));
}

} // extern "C"
