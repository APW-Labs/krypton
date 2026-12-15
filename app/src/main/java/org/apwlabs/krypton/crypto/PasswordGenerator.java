package org.apwlabs.krypton.crypto;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public final class PasswordGenerator {
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIGITS = "0123456789";
    private static final String SYMBOLS = "!@#$%&*-_=+?";
    private static final String LOOKALIKE = "O0oIl1";

    public static char[] generate(int length) {
        return generate(length, true, true, true, true, false);
    }

    public static char[] generate(int length, boolean lower, boolean upper, boolean digits, boolean symbols, boolean clear) {
        List<String> sets = new ArrayList<>();
        if (lower) sets.add(strip(LOWER, clear));
        if (upper) sets.add(strip(UPPER, clear));
        if (digits) sets.add(strip(DIGITS, clear));
        if (symbols) sets.add(strip(SYMBOLS, clear));
        if (sets.isEmpty()) sets.add(strip(LOWER, clear));

        StringBuilder all = new StringBuilder();
        for (String s : sets) {
            all.append(s);
        }

        SecureRandom r = new SecureRandom();
        char[] out = new char[length];
        for (int i = 0; i < length; i++) {
            out[i] = all.charAt(r.nextInt(all.length()));
        }
        for (int i = 0; i < sets.size() && i < length; i++) {
            out[i] = sets.get(i).charAt(r.nextInt(sets.get(i).length()));
        }
        for (int i = length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            char t = out[i];
            out[i] = out[j];
            out[j] = t;
        }
        return out;
    }

    private static String strip(String s, boolean clear) {
        if (!clear) return s;
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (LOOKALIKE.indexOf(c) < 0) {
                b.append(c);
            }
        }
        return b.toString();
    }
}
