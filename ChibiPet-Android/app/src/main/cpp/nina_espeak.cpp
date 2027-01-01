#include <jni.h>
#include <espeak-ng/speak_lib.h>

#include <mutex>
#include <string>

namespace {
std::mutex g_espeak_mutex;
bool g_initialized = false;

bool initialize_espeak(const char* data_root) {
    if (g_initialized) {
        return true;
    }
    const int sample_rate = espeak_Initialize(
        AUDIO_OUTPUT_SYNCHRONOUS,
        100,
        data_root,
        espeakINITIALIZE_PHONEME_IPA
    );
    if (sample_rate <= 0) {
        return false;
    }
    g_initialized = true;
    return true;
}
}  // namespace

extern "C"
JNIEXPORT jstring JNICALL
Java_com_chibipet_NinaEspeakPhonemizer_nativePhonemize(
    JNIEnv* env,
    jobject /* instance */,
    jstring input_text,
    jstring data_root
) {
    if (input_text == nullptr || data_root == nullptr) {
        return nullptr;
    }

    const char* text_utf8 = env->GetStringUTFChars(input_text, nullptr);
    const char* root_utf8 = env->GetStringUTFChars(data_root, nullptr);
    if (text_utf8 == nullptr || root_utf8 == nullptr) {
        if (text_utf8 != nullptr) env->ReleaseStringUTFChars(input_text, text_utf8);
        if (root_utf8 != nullptr) env->ReleaseStringUTFChars(data_root, root_utf8);
        return nullptr;
    }

    std::string phonemes;
    {
        std::lock_guard<std::mutex> guard(g_espeak_mutex);
        if (initialize_espeak(root_utf8) && espeak_SetVoiceByName("id") == EE_OK) {
            const void* cursor = text_utf8;
            // eSpeak returns one clause at a time and advances cursor. Guard
            // against a malformed/no-progress result rather than looping forever.
            for (int clause = 0; cursor != nullptr && clause < 256; ++clause) {
                const void* previous = cursor;
                const char* result = espeak_TextToPhonemes(
                    &cursor,
                    espeakCHARS_UTF8,
                    espeakPHONEMES_IPA
                );
                if (result != nullptr) {
                    phonemes.append(result);
                }
                if (cursor == previous) {
                    break;
                }
            }
        }
    }

    env->ReleaseStringUTFChars(input_text, text_utf8);
    env->ReleaseStringUTFChars(data_root, root_utf8);

    if (phonemes.empty()) {
        return env->NewStringUTF("");
    }
    return env->NewStringUTF(phonemes.c_str());
}
