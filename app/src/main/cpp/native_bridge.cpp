#include <jni.h>

extern "C" JNIEXPORT jint JNICALL
Java_org_apwlabs_krypton_NativeBridge_ping(JNIEnv*, jobject) { return 42; }