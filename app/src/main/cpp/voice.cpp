// Voice message transcripts, worked out on the phone with whisper.cpp.
// The model is read straight out of the app's assets; nothing is downloaded or sent anywhere.

#include <jni.h>
#include <android/asset_manager.h>
#include <android/asset_manager_jni.h>
#include <android/log.h>

#include <atomic>
#include <string>

#include "whisper.h"

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "PyngVoice", __VA_ARGS__)

namespace {

std::atomic<bool> stopping{false};

size_t assetRead(void *ctx, void *out, size_t n) {
    int got = AAsset_read(static_cast<AAsset *>(ctx), out, n);
    return got > 0 ? static_cast<size_t>(got) : 0;
}

bool assetEof(void *ctx) {
    return AAsset_getRemainingLength64(static_cast<AAsset *>(ctx)) <= 0;
}

void assetClose(void *ctx) {
    AAsset_close(static_cast<AAsset *>(ctx));
}

// Text goes back as raw UTF-8 bytes: JNI's own string conversion can't take emoji and other 4-byte characters.
jbyteArray bytes(JNIEnv *env, const std::string &s) {
    jbyteArray b = env->NewByteArray(static_cast<jsize>(s.size()));
    if (b != nullptr) env->SetByteArrayRegion(b, 0, static_cast<jsize>(s.size()), reinterpret_cast<const jbyte *>(s.data()));
    return b;
}

// Hands each new stretch of words back to the app so they show up as they're heard.
struct Live {
    JNIEnv *env;
    jobject sink;
    jmethodID onText;
    std::string text;
};

void onSegment(whisper_context *ctx, whisper_state *, int n_new, void *user) {
    auto *live = static_cast<Live *>(user);
    const int n = whisper_full_n_segments(ctx);
    for (int i = n - n_new; i < n; i++) {
        const char *t = whisper_full_get_segment_text(ctx, i);
        if (t != nullptr) live->text += t;
    }
    if (live->sink == nullptr) return;
    jbyteArray b = bytes(live->env, live->text);
    if (b == nullptr) { live->env->ExceptionClear(); return; }
    live->env->CallVoidMethod(live->sink, live->onText, b);
    if (live->env->ExceptionCheck()) live->env->ExceptionClear();
    live->env->DeleteLocalRef(b);
}

bool shouldStop(void *) { return stopping.load(); }

} // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_com_jpetrydesign_pyng_data_Whisper_nativeLoad(JNIEnv *env, jobject, jobject assets, jstring name) {
    AAssetManager *mgr = AAssetManager_fromJava(env, assets);
    if (mgr == nullptr) return 0;
    const char *path = env->GetStringUTFChars(name, nullptr);
    AAsset *asset = AAssetManager_open(mgr, path, AASSET_MODE_STREAMING);
    env->ReleaseStringUTFChars(name, path);
    if (asset == nullptr) { LOG("model missing"); return 0; }
    whisper_model_loader loader = {asset, assetRead, assetEof, assetClose};
    whisper_context_params cp = whisper_context_default_params();
    cp.use_gpu = false;
    whisper_context *ctx = whisper_init_with_params(&loader, cp);
    if (ctx == nullptr) LOG("model failed to load");
    return reinterpret_cast<jlong>(ctx);
}

extern "C" JNIEXPORT void JNICALL
Java_com_jpetrydesign_pyng_data_Whisper_nativeFree(JNIEnv *, jobject, jlong handle) {
    if (handle != 0) whisper_free(reinterpret_cast<whisper_context *>(handle));
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_jpetrydesign_pyng_data_Whisper_nativeInfo(JNIEnv *env, jobject) {
    return env->NewStringUTF(whisper_print_system_info());
}

extern "C" JNIEXPORT void JNICALL
Java_com_jpetrydesign_pyng_data_Whisper_nativeStop(JNIEnv *, jobject) {
    stopping.store(true);
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_jpetrydesign_pyng_data_Whisper_nativeRun(JNIEnv *env, jobject, jlong handle, jfloatArray audio, jint threads, jobject sink) {
    auto *ctx = reinterpret_cast<whisper_context *>(handle);
    if (ctx == nullptr || audio == nullptr) return nullptr;
    stopping.store(false);

    whisper_full_params p = whisper_full_default_params(WHISPER_SAMPLING_BEAM_SEARCH);
    p.beam_search.beam_size = 4;
    p.n_threads = threads > 0 ? threads : 4;
    p.language = "auto";          // hears which language it is
    p.translate = false;
    p.no_timestamps = true;
    p.no_context = true;
    p.single_segment = false;
    p.print_special = false;
    p.print_progress = false;
    p.print_realtime = false;
    p.print_timestamps = false;
    p.suppress_blank = true;
    p.suppress_nst = true;        // no "[music]" or "(laughs)" in the text

    Live live{env, sink, nullptr, {}};
    if (sink != nullptr) {
        jclass cls = env->GetObjectClass(sink);
        live.onText = env->GetMethodID(cls, "onText", "([B)V");
        env->DeleteLocalRef(cls);
        if (live.onText == nullptr) { env->ExceptionClear(); live.sink = nullptr; }
    }
    p.new_segment_callback = onSegment;
    p.new_segment_callback_user_data = &live;
    p.abort_callback = shouldStop;
    p.abort_callback_user_data = nullptr;

    const jsize n = env->GetArrayLength(audio);
    jfloat *samples = env->GetFloatArrayElements(audio, nullptr);
    const int rc = whisper_full(ctx, p, samples, n);
    env->ReleaseFloatArrayElements(audio, samples, JNI_ABORT);
    if (rc != 0 || stopping.load()) { LOG("transcribe stopped (%d)", rc); return nullptr; }

    std::string out;
    const int segs = whisper_full_n_segments(ctx);
    for (int i = 0; i < segs; i++) {
        const char *t = whisper_full_get_segment_text(ctx, i);
        if (t != nullptr) out += t;
    }
    return bytes(env, out);
}
