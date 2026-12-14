package org.apwlabs.krypton.crypto;

import java.security.SecureRandom;

public final class PasswordGenerator {
    private static final String CHARS = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789!@#$%&*-_=+?";

    public static char[] generate(int length) {
        SecureRandom random = new SecureRandom();
        char[] out = new char[length];

        for (int i=0; i<length; i++) {
            out[i] = CHARS.charAt(random.nextInt(CHARS.length()));
        }

        return out;
    }
}
