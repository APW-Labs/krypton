#include <jni.h>
#include <vector>
#include <sodium.h>

extern "C" JNIEXPORT jint JNICALL
Java_org_apwlabs_krypton_NativeBridge_ping(JNIEnv *, jobject) { return 42; }

extern "C"
JNIEXPORT jbyteArray JNICALL
Java_org_apwlabs_krypton_crypto_Argon2_derive(JNIEnv *env, jclass, jbyteArray pw, jbyteArray salt,
                                              jint ops, jint mem) {
    if (sodium_init() < 0 || !pw || !salt ||
        env->GetArrayLength(salt) != crypto_pwhash_SALTBYTES) {
        return nullptr;
    }
    const jsize n = env->GetArrayLength(pw);
    std::vector<char> p(n + 1, 0);
    unsigned char s[crypto_pwhash_SALTBYTES], out[32];
    env->GetByteArrayRegion(pw, 0, n, reinterpret_cast<jbyte *>(p.data()));
    env->GetByteArrayRegion(salt, 0, sizeof s, reinterpret_cast<jbyte *>(s));
    const int rc = crypto_pwhash(out, sizeof out, p.data(), n, s, ops, static_cast<size_t>(mem),
                                 crypto_pwhash_ALG_ARGON2ID13);
    sodium_memzero(p.data(), p.size());
    jbyteArray result = nullptr;
    if (rc == 0 && (result = env->NewByteArray(sizeof out)))
        env->SetByteArrayRegion(result, 0, sizeof out, reinterpret_cast<jbyte *>(out));
    sodium_memzero(out, sizeof out);
    return result;
}