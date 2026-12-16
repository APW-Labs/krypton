package org.apwlabs.krypton.crypto;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public final class UrlGuard {
    public static final class Checked {
        public final String url, host;
        public final boolean insecure, lookalike;

        Checked(String url, String host, boolean insecure, boolean lookalike) {
            this.url = url;
            this.host = host;
            this.insecure = insecure;
            this.lookalike = lookalike;
        }
    }

    public static Checked check(String input) {
        String s = input == null ? "" : input.trim();
        if (s.isEmpty() || s.length() > 2048) {
            throw new IllegalArgumentException("Enter a web address");
        }
        for (char ch : s.toCharArray()) {
            if (Character.isISOControl(ch) || Character.isWhitespace(ch)) {
                throw new IllegalArgumentException("Addresses can't contain spaces");
            }
        }
        if (!s.contains("://")) {
            if (s.matches("^[A-Za-z][A-Za-z0-9+.-]*:(?!\\d+(/|$)).*")) {
                throw new IllegalArgumentException("Only web addresses can be saved");
            }
            s = "https://" + s;
        }
        URI uri;
        try {
            uri = new URI(s);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("That address isn't valid");
        }

        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("https") && !scheme.equals("http")) {
            throw new IllegalArgumentException("Only web addresses can be saved");
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("Addresses with a username are blocked because they can disguise a site");
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalArgumentException("That address isn't valid");
        }
        host = host.toLowerCase(Locale.ROOT);

        StringBuilder out = new StringBuilder(scheme).append("://").append(host);
        if (uri.getPort() != -1) out.append(':').append(uri.getPort());
        if (uri.getRawPath() != null) out.append(uri.getRawPath());
        if (uri.getRawQuery() != null) out.append('?').append(uri.getRawQuery());
        if (uri.getRawFragment() != null) out.append('#').append(uri.getRawFragment());
        return new Checked(out.toString(), host, scheme.equals("http"), host.contains("xn--"));
    }
}