cmake_minimum_required(VERSION 3.22.1)
project(stockfish_jni LANGUAGES CXX)

set(SF_SRC "${CMAKE_CURRENT_SOURCE_DIR}/../../../../../src")

# Auto-discover Stockfish C++ sources so future major Stockfish releases
# that add or rename NNUE/engine files compile automatically without manual edits.
file(GLOB_RECURSE STOCKFISH_SOURCES CONFIGURE_DEPENDS
    "${SF_SRC}/*.cpp"
)
list(FILTER STOCKFISH_SOURCES EXCLUDE REGEX ".*/main\\.cpp$")
list(FILTER STOCKFISH_SOURCES EXCLUDE REGEX ".*/universal/.*")

add_library(stockfish_jni SHARED
    stockfish_jni.cpp
    ${STOCKFISH_SOURCES}
)

target_include_directories(stockfish_jni PRIVATE
    ${SF_SRC}
)

target_compile_options(stockfish_jni PRIVATE
    -std=c++17
    -O3
    -fno-exceptions
    -DNNUE_EMBEDDING_OFF
    -DNDEBUG
    -Wall
    -Wno-unused-parameter
    -Wno-sign-compare
)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(stockfish_jni PRIVATE
        -DIS_64BIT
        -DUSE_NEON=8
        -DUSE_POPCNT
        -march=armv8.2-a+dotprod
        -DUSE_NEON_DOTPROD
    )
elseif(ANDROID_ABI STREQUAL "armeabi-v7a")
    target_compile_options(stockfish_jni PRIVATE
        -DUSE_NEON=7
        -mfpu=neon
    )
elseif(ANDROID_ABI STREQUAL "x86_64")
    target_compile_options(stockfish_jni PRIVATE
        -DIS_64BIT
        -DUSE_POPCNT
        -DUSE_SSE2
        -DUSE_SSSE3
        -DUSE_SSE41
        -msse4.1
        -mpopcnt
    )
endif()

target_link_options(stockfish_jni PRIVATE
    -Wl,-z,max-page-size=16384
)

target_link_libraries(stockfish_jni
    log
    android
)
