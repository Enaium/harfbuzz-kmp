# Builds HarfBuzz as a static library, merges the handle-based C wrapper
# (hb_kmp_api.c) into a copy of the archive, and emits it at
# HB_KMP_OUTPUT_DIR/libharfbuzz.a. The Kotlin/Native cinterop definition
# embeds that archive into the published klib.
cmake_minimum_required(VERSION 3.21)
project(harfbuzz-kmp-native C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(NOT DEFINED HB_SOURCE_DIR)
    set(HB_SOURCE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../../harfbuzz")
endif()
if(NOT DEFINED HB_KMP_OUTPUT_DIR)
    set(HB_KMP_OUTPUT_DIR "${CMAKE_CURRENT_BINARY_DIR}/out")
endif()

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(HB_BUILD_UTILS OFF CACHE BOOL "" FORCE)
set(HB_BUILD_SUBSET OFF CACHE BOOL "" FORCE)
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

add_subdirectory(${HB_SOURCE_DIR} harfbuzz)
set_target_properties(harfbuzz PROPERTIES POSITION_INDEPENDENT_CODE ON)

add_library(harfbuzz-kmp-api OBJECT hb_kmp_api.c)
target_include_directories(harfbuzz-kmp-api PRIVATE ${HB_SOURCE_DIR}/src ${CMAKE_CURRENT_SOURCE_DIR})

set(HB_KMP_MERGED_ARCHIVE "${HB_KMP_OUTPUT_DIR}/libharfbuzz.a")
add_custom_command(
    OUTPUT ${HB_KMP_MERGED_ARCHIVE}
    COMMAND ${CMAKE_COMMAND} -E make_directory ${HB_KMP_OUTPUT_DIR}
    COMMAND ${CMAKE_COMMAND} -E copy_if_different $<TARGET_FILE:harfbuzz> ${HB_KMP_MERGED_ARCHIVE}
    COMMAND ${CMAKE_AR} rcs ${HB_KMP_MERGED_ARCHIVE} $<TARGET_OBJECTS:harfbuzz-kmp-api>
    DEPENDS harfbuzz $<TARGET_OBJECTS:harfbuzz-kmp-api>
    COMMENT "Merging the harfbuzz-kmp C wrapper into libharfbuzz.a"
)
add_custom_target(harfbuzz-kmp-merged ALL DEPENDS ${HB_KMP_MERGED_ARCHIVE})
