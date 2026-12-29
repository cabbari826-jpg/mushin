// The bridge between Kotlin (app.mushin.data.WhisperNative) and whisper.cpp: load a model, turn
// 16 kHz mono float audio into text, free the model. Nothing leaves the phone.
#include <jni.h>
#include <string>
#include <thread>
#include <algorithm>
#include "whisper.h"

extern "C" JNIEXPORT jlong JNICALL
Java_app_mushin_data_WhisperNative_init(JNIEnv *env, jobject, jstring path) {
    const char *p = env->GetStringUTFChars(path, nullptr);
    whisper_context_params cp = whisper_context_default_params();
    cp.use_gpu = false;
    whisper_context *ctx = whisper_init_from_file_with_params(p, cp);
    env->ReleaseStringUTFChars(path, p);
    return reinterpret_cast<jlong>(ctx);
}

extern "C" JNIEXPORT void JNICALL
Java_app_mushin_data_WhisperNative_free(JNIEnv *, jobject, jlong h) {
    if (h) whisper_free(reinterpret_cast<whisper_context *>(h));
}

extern "C" JNIEXPORT jstring JNICALL
Java_app_mushin_data_WhisperNative_transcribe(JNIEnv *env, jobject, jlong h, jfloatArray audio, jstring lang, jstring prompt) {
    auto *ctx = reinterpret_cast<whisper_context *>(h);
    if (!ctx) return env->NewStringUTF("");
    jsize n = env->GetArrayLength(audio);
    jfloat *pcm = env->GetFloatArrayElements(audio, nullptr);
    const char *l = env->GetStringUTFChars(lang, nullptr);
    const char *pr = env->GetStringUTFChars(prompt, nullptr);
    whisper_full_params wp = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    wp.n_threads = std::max(1, std::min(4, (int) std::thread::hardware_concurrency() - 1));
    wp.language = l;
    wp.translate = false;
    wp.no_context = true;
    wp.single_segment = false;
    wp.print_progress = false; wp.print_realtime = false; wp.print_special = false; wp.print_timestamps = false;
    wp.suppress_blank = true;
    wp.suppress_nst = true;
    if (pr[0]) wp.initial_prompt = pr;
    std::string out;
    if (whisper_full(ctx, wp, pcm, n) == 0) {
        int k = whisper_full_n_segments(ctx);
        for (int i = 0; i < k; i++) out += whisper_full_get_segment_text(ctx, i);
    }
    env->ReleaseStringUTFChars(prompt, pr);
    env->ReleaseStringUTFChars(lang, l);
    env->ReleaseFloatArrayElements(audio, pcm, JNI_ABORT);
    return env->NewStringUTF(out.c_str());
}
