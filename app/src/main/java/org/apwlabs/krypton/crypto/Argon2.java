package org.apwlabs.krypton.crypto;

final class Argon2 {
    static {
        System.loadLibrary("vaultnative");
    }

    static void load() { }
    static native byte[] derive(byte[] password, byte[] salt, int ops, int memBytes);
}
