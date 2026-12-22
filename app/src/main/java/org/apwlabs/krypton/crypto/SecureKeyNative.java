package org.apwlabs.krypton.crypto;

final class SecureKeyNative {
    static {
        Argon2.load();
    }

    static native long create(byte[] key);

    static native byte[] derive(long handle, byte[] label);

    static native boolean same(long handle, byte[] candidate);

    static native byte[] export(long handle);

    static native void destroy(long handle);
}