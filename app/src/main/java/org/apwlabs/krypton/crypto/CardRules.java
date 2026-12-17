package org.apwlabs.krypton.crypto;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CardRules {
    public enum Brand {
        VISA("Visa", 3), MASTERCARD("Mastercard", 3), AMEX("American Express", 4), DISCOVER("Discover", 3), RUPAY("RuPay", 3), UNKNOWN("Card", 3);
        public final String label;
        public final int cvvLength;

        Brand(String label, int cvvLength) {
            this.label = label;
            this.cvvLength = cvvLength;
        }
    }

    private static final Pattern EXPIRY = Pattern.compile("^(\\d{1,2})\\s*/\\s*(\\d{2}|\\d{4})$");

    public static String normalize(String raw) {
        return raw == null ? "" : raw.replace(" ", "").replace("-", "");
    }

    public static boolean luhn(String digits) {
        if (!digits.matches("\\d+")) return false;
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    public static Brand brand(String digits) {
        if (digits.isEmpty() || !digits.matches("\\d+")) return Brand.UNKNOWN;
        if (digits.startsWith("4")) return Brand.VISA;
        int p2 = prefix(digits, 2), p3 = prefix(digits, 3), p4 = prefix(digits, 4);
        if (p2 == 34 || p2 == 37) return Brand.AMEX;
        if ((p2 >= 51 && p2 <= 55) || (p4 >= 2221 && p4 <= 2720)) return Brand.MASTERCARD;
        if (p4 == 6011 || (p3 >= 644 && p3 <= 649)) return Brand.DISCOVER;
        if (p2 == 60 || p2 == 65 || p2 == 81 || p2 == 82 || p3 == 508) return Brand.RUPAY;
        return Brand.UNKNOWN;
    }

    private static int prefix(String digits, int n) {
        return digits.length() < n ? -1 : Integer.parseInt(digits.substring(0, n));
    }

    public static boolean valid(String digits) {
        if (!digits.matches("\\d{12,19}") || !luhn(digits)) return false;
        switch (brand(digits)) {
            case AMEX:
                return digits.length() == 15;
            case MASTERCARD:
            case RUPAY:
                return digits.length() == 16;
            case VISA:
                return digits.length() == 13 || digits.length() == 16 || digits.length() == 19;
            default:
                return true;
        }
    }

    public static String format(String digits) {
        return group(digits, brand(digits));
    }

    private static String group(String text, Brand brand) {
        int[] groups = brand == Brand.AMEX ? new int[]{4, 6, 5} : new int[]{4, 4, 4, 4, 3};
        StringBuilder out = new StringBuilder();
        int pos = 0;
        for (int g : groups) {
            if (pos >= text.length()) break;
            if (out.length() > 0) out.append(' ');
            int end = Math.min(pos + g, text.length());
            out.append(text, pos, end);
            pos = end;
        }
        if (pos < text.length()) out.append(' ').append(text.substring(pos));
        return out.toString();
    }

    public static String mask(String digits) {
        if (digits.length() < 8) return "••••";
        String hidden = "•".repeat(digits.length() - 4) + digits.substring(digits.length() - 4);
        return group(hidden, brand(digits));
    }

    public static int[] parseExpiry(String raw) {
        Matcher m = EXPIRY.matcher(raw == null ? "" : raw.trim());
        if (!m.matches()) return null;
        int month = Integer.parseInt(Objects.requireNonNull(m.group(1)));
        int year = Integer.parseInt(Objects.requireNonNull(m.group(2)));
        if (year < 100) year += 2000;
        return month >= 1 && month <= 12 ? new int[]{month, year} : null;
    }

    public static boolean expired(int month, int year, int nowMonth, int nowYear) {
        return year < nowYear || (year == nowYear && month < nowMonth);
    }
}