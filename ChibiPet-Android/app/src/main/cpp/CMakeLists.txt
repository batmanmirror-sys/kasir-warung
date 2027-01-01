cmake_minimum_required(VERSION 3.22.1)
project(chibipet_espeak LANGUAGES C CXX)

if(NOT DEFINED ESPEAK_NG_ROOT OR NOT EXISTS "${ESPEAK_NG_ROOT}/CMakeLists.txt")
    message(FATAL_ERROR "Pinned eSpeak NG source was not checked out at ESPEAK_NG_ROOT")
endif()

# Chibi Pet only needs eSpeak's text-to-IPA frontend, not its own audio engine.
set(ENABLE_TESTS OFF CACHE BOOL "" FORCE)
set(COMPILE_INTONATIONS OFF CACHE BOOL "" FORCE)
set(USE_MBROLA OFF CACHE BOOL "" FORCE)
set(USE_LIBSONIC OFF CACHE BOOL "" FORCE)
set(USE_LIBPCAUDIO OFF CACHE BOOL "" FORCE)
set(USE_SPEECHPLAYER OFF CACHE BOOL "" FORCE)
set(USE_ASYNC OFF CACHE BOOL "" FORCE)
set(ESPEAK_COMPAT OFF CACHE BOOL "" FORCE)

add_subdirectory("${ESPEAK_NG_ROOT}" "${CMAKE_CURRENT_BINARY_DIR}/espeak-ng")

add_library(chibiespeak SHARED nina_espeak.cpp)
target_include_directories(chibiespeak PRIVATE "${ESPEAK_NG_ROOT}/src/include")
find_library(android-log log)
target_link_libraries(chibiespeak PRIVATE espeak-ng ${android-log})
