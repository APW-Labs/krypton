#include <jni.h>
#include <sodium.h>
#include <mutex>
#include <vector>

namespace {
    constexpr size_t KEY = 32;
    std::mutex gate;

    jbyteArray toJava(JNIEnv *env, const unsigned char *data, size_t n) {
        jbyteArray out = env->NewByteArray(static_cast<jsize>(n));
        if (out)
            env->SetByteArrayRegion(out, 0, static_cast<jsize>(n),
                                    reinterpret_cast<const jbyte *>(data));
        return out;
    }
}

extern "C" {
JNIEXPORT jlong JNICALL
Java_org_apwlabs_krypton_crypto_SecureKeyNative_create(JNIEnv *env, jclass, jbyteArray key) {
    if (sodium_init() < 0 || !key || env->GetArrayLength(key) != KEY) return 0;
    auto *p = static_cast<unsigned char *>(sodium_malloc(KEY));
    if (!p) return 0;
    env->GetByteArrayRegion(key, 0, KEY, reinterpret_cast<jbyte *>(p));
    sodium_mprotect_noaccess(p);
    return reinterpret_cast<jlong>(p);
}

JNIEXPORT jbyteArray JNICALL
Java_org_apwlabs_krypton_crypto_SecureKeyNative_derive(JNIEnv *env, jclass, jlong handle,
                                                       jbyteArray label) {
    if (!handle || !label) return nullptr;
    const jsize n = env->GetArrayLength(label);
    std::vector<unsigned char> in(static_cast<size_t>(n));
    env->GetByteArrayRegion(label, 0, n, reinterpret_cast<jbyte *>(in.data()));
    auto *key = reinterpret_cast<unsigned char *>(handle);
    unsigned char out[crypto_auth_hmacsha256_BYTES];
    int rc;
    {
        std::lock_guard<std::mutex> lock(gate);
        sodium_mprotect_readonly(key);
        rc = crypto_auth_hmacsha256(out, in.data(), in.size(), key);
        sodium_mprotect_noaccess(key);
    }
    jbyteArray result = rc == 0 ? toJava(env, out, sizeof out) : nullptr;
    sodium_memzero(out, sizeof out);
    return result;
}

JNIEXPORT jboolean JNICALL
Java_org_apwlabs_krypton_crypto_SecureKeyNative_same(JNIEnv *env, jclass, jlong handle,
                                                     jbyteArray candidate) {
    if (!handle || !candidate || env->GetArrayLength(candidate) != KEY) return JNI_FALSE;
    unsigned char copy[KEY];
    env->GetByteArrayRegion(candidate, 0, KEY, reinterpret_cast<jbyte *>(copy));
    auto *key = reinterpret_cast<unsigned char *>(handle);
    bool equal;
    {
        std::lock_guard<std::mutex> lock(gate);
        sodium_mprotect_readonly(key);
        equal = sodium_memcmp(key, copy, KEY) == 0;
        sodium_mprotect_noaccess(key);
    }
    sodium_memzero(copy, KEY);
    return equal ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jbyteArray JNICALL
Java_org_apwlabs_krypton_crypto_SecureKeyNative_export(JNIEnv *env, jclass, jlong handle) {
    if (!handle) return nullptr;
    auto *key = reinterpret_cast<unsigned char *>(handle);
    unsigned char copy[KEY];
    {
        std::lock_guard<std::mutex> lock(gate);
        sodium_mprotect_readonly(key);
        memcpy(copy, key, KEY);
        sodium_mprotect_noaccess(key);
    }
    jbyteArray result = toJava(env, copy, KEY);
    sodium_memzero(copy, KEY);
    return result;
}

JNIEXPORT void JNICALL
Java_org_apwlabs_krypton_crypto_SecureKeyNative_destroy(JNIEnv *, jclass, jlong handle) {
    if (!handle) return;
    auto *key = reinterpret_cast<unsigned char *>(handle);
    std::lock_guard<std::mutex> lock(gate);
    sodium_mprotect_readwrite(key);
    sodium_free(key);
}

}