package org.apwlabs.krypton.crypto;

import java.util.Locale;

public class IdRules {
    public enum Type {
        AADHAAR("Aadhaar card"), PAN("PAN card"), LICENCE("Driving licence"), PASSPORT("Passport"), VOTER("Voter ID"), OTHER("Other ID");

        public final String label;

        Type(String label) {
            this.label = label;
        }
    }

    private static final String PAN = "[A-Z]{3}[ABCFGHLJPT][A-Z]\\d{4}[A-Z]";
    private static final String LICENCE = "[A-Z]{2}\\d{2}(19|20)\\d{2}\\d{7}";
    private static final String PASSPORT = "[A-PR-WY]\\d{7}";
    private static final String VOTER = "[A-Z]{3}\\d{7}";

    private static final int[][] D = {{0, 1, 2, 3, 4, 5, 6, 7, 8, 9}, {1, 2, 3, 4, 0, 6, 7, 8, 9, 5}, {2, 3, 4, 0, 1, 7, 8, 9, 5, 6}, {3, 4, 0, 1, 2, 8, 9, 5, 6, 7}, {4, 0, 1, 2, 3, 9, 5, 6, 7, 8}, {5, 9, 8, 7, 6, 0, 4, 3, 2, 1}, {6, 5, 9, 8, 7, 1, 0, 4, 3, 2}, {7, 6, 5, 9, 8, 2, 1, 0, 4, 3}, {8, 7, 6, 5, 9, 3, 2, 1, 0, 4}, {9, 8, 7, 6, 5, 4, 3, 2, 1, 0}};
    private static final int[][] P = {{0, 1, 2, 3, 4, 5, 6, 7, 8, 9}, {1, 5, 7, 6, 2, 8, 3, 0, 9, 4}, {5, 8, 0, 3, 7, 9, 6, 1, 4, 2}, {8, 9, 1, 6, 0, 4, 3, 5, 2, 7}, {9, 4, 5, 3, 1, 2, 6, 8, 7, 0}, {4, 2, 8, 6, 5, 7, 3, 9, 0, 1}, {2, 7, 9, 3, 8, 0, 6, 4, 1, 5}, {7, 0, 4, 6, 9, 1, 3, 2, 5, 8}};
    private static final int[] INV = {0, 4, 3, 2, 1, 5, 6, 7, 8, 9};

    public static String normalize(String raw) {
        return raw == null ? "" : raw.toUpperCase(Locale.ROOT).replace(" ", "").replace("-", "");
    }

    public static boolean verhoeff(String digits) {
        if (!digits.matches("\\d+")) return false;
        int c = 0;
        for (int i = 0; i < digits.length(); i++)
            c = D[c][P[i % 8][digits.charAt(digits.length() - 1 - i) - '0']];
        return c == 0;
    }

    public static int checkDigit(String digits) {
        int c = 0;
        for (int i = 0; i < digits.length(); i++)
            c = D[c][P[(i + 1) % 8][digits.charAt(digits.length() - 1 - i) - '0']];
        return INV[c];
    }

    public static Type suggest(String raw) {
        for (Type t : new Type[]{Type.AADHAAR, Type.PAN, Type.VOTER, Type.PASSPORT, Type.LICENCE}) {
            if (valid(t, raw)) return t;
        }
        return null;
    }

    public static boolean valid(Type type, String raw) {
        String n = normalize(raw);
        switch (type) {
            case AADHAAR:
                return n.matches("[2-9]\\d{11}") && verhoeff(n);
            case PAN:
                return n.matches(PAN);
            case LICENCE:
                return n.matches(LICENCE);
            case PASSPORT:
                return n.matches(PASSPORT);
            case VOTER:
                return n.matches(VOTER);
            default:
                return !n.isEmpty();
        }
    }

    public static boolean blocking(Type type) {
        return type == Type.AADHAAR || type == Type.PAN;
    }

    public static String format(Type type, String raw) {
        String n = normalize(raw);
        if (type == Type.AADHAAR && n.length() == 12)
            return n.substring(0, 4) + " " + n.substring(4, 8) + " " + n.substring(8);
        if (type == Type.LICENCE && n.length() == 15)
            return n.substring(0, 4) + " " + n.substring(4, 8) + " " + n.substring(8);
        return n;
    }

    public static String mask(Type type, String raw) {
        String n = normalize(raw);
        if (n.length() <= 4) return "••••";
        char[] hidden = new char[n.length() - 4];
        java.util.Arrays.fill(hidden, type == Type.AADHAAR ? 'X' : '•');
        return format(type, new String(hidden) + n.substring(n.length() - 4));
    }
}
