package org.apwlabs.krypton.autofill;

import java.net.IDN;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class HostMatch {
    private static final Pattern HOST = Pattern.compile("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+$");
    private static final Pattern PACKAGE = Pattern.compile("^[a-z][a-z0-9_]*(\\.[a-z0-9_]+)+$");
    private static final Set<String> SUFFIXES = new HashSet<>(Arrays.asList("co.uk", "org.uk", "ac.uk", "gov.uk", "com.au", "net.au", "org.au", "co.in", "co.jp", "com.br", "co.nz", "co.za", "com.cn", "com.mx"));

    public static String normalize(String raw) {
        if (raw == null) return null;

        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return null;
        if (s.startsWith("android:")) {
            String pkg = s.substring(8).trim();
            return PACKAGE.matcher(pkg).matches() ? "android:" + pkg : null;
        }
        int scheme = s.indexOf("://");
        if (scheme >= 0) s = s.substring(scheme + 3);
        int end = s.length();
        for (char stop : new char[]{'/', '?', '#'}) {
            int i = s.indexOf(stop);
            if (i >= 0 && i < end) end = i;
        }
        s = s.substring(0, end);
        int at = s.lastIndexOf('@');
        if (at >= 0) s = s.substring(at + 1);
        int colon = s.indexOf(':');
        if (colon >= 0) s = s.substring(0, colon);
        while (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        if (s.startsWith("www.")) s = s.substring(4);
        try {
            s = IDN.toASCII(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
        s = s.toLowerCase(Locale.ROOT);
        return HOST.matcher(s).matches() && !SUFFIXES.contains(s) ? s : null;
    }

    public static boolean matches(String requestHost, String savedHost) {
        if (requestHost == null || savedHost == null) return false;
        boolean requestIsApp = requestHost.startsWith("android:"), savedIsApp = savedHost.startsWith("android:");
        if (requestIsApp || savedIsApp) {
            return requestIsApp && savedIsApp && requestHost.equals(savedHost);
        }
        return requestHost.equals(savedHost) || requestHost.endsWith("." + savedHost);
    }
}