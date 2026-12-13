# Builds HarfBuzz core + subset static libraries for the Emscripten (wasmJs)
# target. Gradle's linkWasmHarfBuzz task links the C wrapper with both archives.
cmake_minimum_required(VERSION 3.21)
project(harfbuzz-kmp-wasm C CXX)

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

add_subdirectory(${HB_SOURCE_DIR} harfbuzz)

add_custom_command(
    OUTPUT ${HB_KMP_OUTPUT_DIR}/libharfbuzz.a
    COMMAND ${CMAKE_COMMAND} -E make_directory ${HB_KMP_OUTPUT_DIR}
    COMMAND ${CMAKE_COMMAND} -E copy_if_different $<TARGET_FILE:harfbuzz> ${HB_KMP_OUTPUT_DIR}/libharfbuzz.a
    DEPENDS harfbuzz
    COMMENT "Copying HarfBuzz static library for wasm"
)
add_custom_command(
    OUTPUT ${HB_KMP_OUTPUT_DIR}/libharfbuzz-subset.a
    COMMAND ${CMAKE_COMMAND} -E copy_if_different $<TARGET_FILE:harfbuzz-subset> ${HB_KMP_OUTPUT_DIR}/libharfbuzz-subset.a
    DEPENDS harfbuzz-subset
    COMMENT "Copying HarfBuzz subset static library for wasm"
)
add_custom_target(harfbuzz-kmp-wasm-merged ALL
    DEPENDS ${HB_KMP_OUTPUT_DIR}/libharfbuzz.a ${HB_KMP_OUTPUT_DIR}/libharfbuzz-subset.a)
