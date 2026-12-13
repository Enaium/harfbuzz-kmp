# Builds HarfBuzz core + subset as static libraries and the handle-based C
# wrapper as a third archive. Kotlin/Native cinterop links all three and embeds
# them into the published klib.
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

# glibc 2.38+ redirects strtol to __isoc23_strtol under _GNU_SOURCE. The
# Kotlin/Native linker uses an older sysroot, so disable that redirect when
# building Linux static libraries.
if(CMAKE_SYSTEM_NAME STREQUAL "Linux" AND NOT ANDROID)
    add_compile_options(-include "${CMAKE_CURRENT_SOURCE_DIR}/glibc_compat.h")
endif()

add_subdirectory(${HB_SOURCE_DIR} harfbuzz)
set_target_properties(harfbuzz PROPERTIES POSITION_INDEPENDENT_CODE ON)

add_library(harfbuzz-kmp-wrapper STATIC hb_kmp_api_all.c)
target_include_directories(harfbuzz-kmp-wrapper PRIVATE ${HB_SOURCE_DIR}/src ${CMAKE_CURRENT_SOURCE_DIR})
set_target_properties(harfbuzz-kmp-wrapper PROPERTIES
    OUTPUT_NAME harfbuzz-kmp
    ARCHIVE_OUTPUT_DIRECTORY ${HB_KMP_OUTPUT_DIR}
)
add_dependencies(harfbuzz-kmp-wrapper harfbuzz harfbuzz-subset)

add_custom_command(
    OUTPUT ${HB_KMP_OUTPUT_DIR}/libharfbuzz.a
    COMMAND ${CMAKE_COMMAND} -E make_directory ${HB_KMP_OUTPUT_DIR}
    COMMAND ${CMAKE_COMMAND} -E copy_if_different $<TARGET_FILE:harfbuzz> ${HB_KMP_OUTPUT_DIR}/libharfbuzz.a
    DEPENDS harfbuzz
    COMMENT "Copying the HarfBuzz static library"
)
add_custom_command(
    OUTPUT ${HB_KMP_OUTPUT_DIR}/libharfbuzz-subset.a
    COMMAND ${CMAKE_COMMAND} -E copy_if_different $<TARGET_FILE:harfbuzz-subset> ${HB_KMP_OUTPUT_DIR}/libharfbuzz-subset.a
    DEPENDS harfbuzz-subset
    COMMENT "Copying the HarfBuzz subset static library"
)
add_custom_target(harfbuzz-kmp-copy ALL
    DEPENDS ${HB_KMP_OUTPUT_DIR}/libharfbuzz.a ${HB_KMP_OUTPUT_DIR}/libharfbuzz-subset.a harfbuzz-kmp-wrapper)
