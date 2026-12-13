cmake_minimum_required(VERSION 3.21)

project(harfbuzz-kmp-jni C CXX)
set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(NOT DEFINED HB_SOURCE_DIR)
    set(HB_SOURCE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../harfbuzz")
endif()

# Build the core HarfBuzz library statically and link it into the JNI shared
# library, so the JVM artifact has no external HarfBuzz dependency.
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(HB_BUILD_UTILS OFF CACHE BOOL "" FORCE)
set(HB_BUILD_SUBSET ON CACHE BOOL "" FORCE)
set(HB_BUILD_RASTER OFF CACHE BOOL "" FORCE)
set(HB_BUILD_VECTOR OFF CACHE BOOL "" FORCE)
set(HB_BUILD_GPU OFF CACHE BOOL "" FORCE)
set(HB_HAVE_GLIB OFF CACHE BOOL "" FORCE)
set(HB_HAVE_GOBJECT OFF CACHE BOOL "" FORCE)
set(HB_HAVE_FREETYPE OFF CACHE BOOL "" FORCE)
set(HB_HAVE_CAIRO OFF CACHE BOOL "" FORCE)
set(HB_HAVE_ICU OFF CACHE BOOL "" FORCE)
set(HB_HAVE_GRAPHITE2 OFF CACHE BOOL "" FORCE)
set(HB_HAVE_CORETEXT OFF CACHE BOOL "" FORCE)
set(HB_HAVE_UNISCRIBE OFF CACHE BOOL "" FORCE)
set(HB_HAVE_GDI OFF CACHE BOOL "" FORCE)
set(HB_HAVE_DIRECTWRITE OFF CACHE BOOL "" FORCE)
set(HB_BUILD_GPU_DEMO OFF CACHE STRING "" FORCE)

# Keep the Linux JNI libraries runnable on glibc older than 2.38 by disabling
# glibc's C23 strtol redirection (see harfbuzz-kmp/native/glibc_compat.h).
if(CMAKE_SYSTEM_NAME STREQUAL "Linux" AND NOT ANDROID)
    add_compile_options(
        -include "${CMAKE_CURRENT_SOURCE_DIR}/../harfbuzz-kmp/native/glibc_compat.h"
    )
endif()

add_subdirectory(${HB_SOURCE_DIR} harfbuzz)

# HarfBuzz is linked into a shared library, so its objects must be PIC on
# Linux (macOS and MinGW are PIC by default).
set_target_properties(harfbuzz PROPERTIES POSITION_INDEPENDENT_CODE ON)

add_library(harfbuzz_jni SHARED
    jni_harfbuzz.cpp
    ${CMAKE_CURRENT_SOURCE_DIR}/../harfbuzz-kmp/native/hb_kmp_api.c
    ${CMAKE_CURRENT_SOURCE_DIR}/../harfbuzz-kmp/native/hb_kmp_extra.c
)
set_target_properties(harfbuzz_jni PROPERTIES OUTPUT_NAME harfbuzz_jni)

target_include_directories(harfbuzz_jni PRIVATE
    ${HB_SOURCE_DIR}/src
    ${CMAKE_CURRENT_SOURCE_DIR}/../harfbuzz-kmp/native
    ${CMAKE_CURRENT_SOURCE_DIR}
)

if(ANDROID_JNI)
    # Android NDK sysroot provides jni.h.
elseif(JNI_INCLUDE_DIR)
    target_include_directories(harfbuzz_jni PRIVATE ${JNI_INCLUDE_DIR})
else()
    find_package(JNI REQUIRED)
    target_include_directories(harfbuzz_jni PRIVATE ${JNI_INCLUDE_DIRS})
endif()
if(JNI_INCLUDE_DIR_PLATFORM)
    target_include_directories(harfbuzz_jni PRIVATE ${JNI_INCLUDE_DIR_PLATFORM})
endif()

target_link_libraries(harfbuzz_jni PRIVATE harfbuzz harfbuzz-subset)

if(WIN32)
    set_target_properties(harfbuzz_jni PROPERTIES PREFIX "")
endif()
