package org.apwlabs.krypton.crypto;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class PasswordPolicy {
    public static final int RECOMMENDED = 14, SHORT_MIN = 8;
    private static final double SHORT_MIN_BITS = 45;

    private static final String[] COMMON = {"password", "passw0rd", "p@ssw0rd", "p@ssword", "qwerty", "qwertyuiop", "asdfghjkl", "zxcvbnm", "letmein", "welcome", "iloveyou", "admin", "administrator", "login", "monkey", "dragon", "football", "baseball", "master", "sunshine", "princess", "shadow", "superman", "batman", "trustno1", "abc123", "123456", "12345678", "123456789", "1234567890", "111111", "000000", "123123", "654321", "1q2w3e4r", "1qaz2wsx", "qazwsx", "changeme", "secret", "vault", "krypton", "india", "india123", "krishna", "ganesh", "hanuman", "jaishreeram", "cricket", "sachin", "mumbai", "delhi", "bollywood"};

    public static int length(byte[] utf8) {
        int n = 0;
        for (byte b : utf8) if ((b & 0xC0) != 0x80) n++;
        return n;
    }

    public static double bits(byte[] pw) {
        boolean lower = false, upper = false, digit = false, symbol = false, other = false;
        for (byte b : pw) {
            int c = b & 0xFF;
            if (c >= 'a' && c <= 'z') lower = true;
            else if (c >= 'A' && c <= 'Z') upper = true;
            else if (c >= '0' && c <= '9') digit = true;
            else if (c < 0x80) symbol = true;
            else other = true;
        }
        int pool = (lower ? 26 : 0) + (upper ? 26 : 0) + (digit ? 10 : 0) + (symbol ? 33 : 0) + (other ? 100 : 0);
        return pool == 0 ? 0 : length(pw) * (Math.log(pool) / Math.log(2));
    }

    public static String check(byte[] pw, int minLength) {
        int min = Math.max(minLength, SHORT_MIN);
        int len = length(pw);
        if (len < min) return "Use at least " + min + " characters";
        byte[] lower = lowerAscii(pw);
        try {
            if (isCommon(lower)) return "That password is too common";
            if (isPattern(lower)) return "Avoid repeated or sequential characters";
            if (len < RECOMMENDED && bits(pw) < SHORT_MIN_BITS)
                return "Mix capitals, numbers and symbols, or make it longer";
            return null;
        } finally {
            Arrays.fill(lower, (byte) 0);
        }
    }

    private static byte[] lowerAscii(byte[] in) {
        byte[] out = in.clone();
        for (int i = 0; i < out.length; i++) if (out[i] >= 'A' && out[i] <= 'Z') out[i] += 32;
        return out;
    }

    private static boolean isCommon(byte[] p) {
        for (String entry : COMMON) {
            byte[] e = entry.getBytes(StandardCharsets.US_ASCII);
            if (Arrays.equals(p, e)) return true;
            if (e.length >= 6 && p.length <= e.length + 6 && contains(p, e)) return true;
        }
        return false;
    }

    private static boolean contains(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }

    private static boolean isPattern(byte[] p) {
        boolean same = true, up = true, down = true;
        for (int i = 1; i < p.length; i++) {
            if (p[i] != p[0]) same = false;
            if (p[i] - p[i - 1] != 1) up = false;
            if (p[i - 1] - p[i] != 1) down = false;
        }
        return same || up || down;
    }
}