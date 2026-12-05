# Voice message transcripts: whisper.cpp, built into the app and run on the phone.
cmake_minimum_required(VERSION 3.18)
project(pyngvoice C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Always optimised: an unoptimised build would take minutes per message.
set(CMAKE_BUILD_TYPE Release CACHE STRING "" FORCE)

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(WHISPER_ALL_WARNINGS OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_BACKEND_DL OFF CACHE BOOL "" FORCE)

# The fast math instructions phones have had since about 2018 (and the emulator's PC chip has).
# The app checks the phone has them before loading this; older phones use the built-in speech engine.
if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(GGML_CPU_ARM_ARCH "armv8.2-a+dotprod+fp16" CACHE STRING "" FORCE)
elseif(ANDROID_ABI STREQUAL "x86_64")
    foreach(f GGML_SSE42 GGML_AVX GGML_AVX2 GGML_FMA GGML_F16C)
        set(${f} ON CACHE BOOL "" FORCE)
    endforeach()
endif()

include(FetchContent)
FetchContent_Declare(
    whisper
    GIT_REPOSITORY https://github.com/ggml-org/whisper.cpp.git
    GIT_TAG v1.9.6
    GIT_SHALLOW TRUE
)
FetchContent_MakeAvailable(whisper)

add_library(pyngvoice SHARED voice.cpp)
target_compile_options(pyngvoice PRIVATE -O3 -fvisibility=hidden -ffunction-sections -fdata-sections)
target_link_options(pyngvoice PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL)
find_library(LOG_LIB log)
target_link_libraries(pyngvoice PRIVATE whisper android ${LOG_LIB})
