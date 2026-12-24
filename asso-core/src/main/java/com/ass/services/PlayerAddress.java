package com.ass.services;

import com.ass.exceptions.InvalidBrandingException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.regex.Pattern;

/** Turns what the admin typed into the address a phone can open: scheme, host and port, nothing else. */
final class PlayerAddress {

    static final int MAX_LENGTH = 200;

    private static final int MAX_PORT = 65_535;
    // Addresses that mean "this device": on a phone, that is the phone.
    private static final Pattern THIS_DEVICE =
            Pattern.compile("localhost|.*\\.localhost|127\\..*|0\\.0\\.0\\.0|\\[::1?]");

    private PlayerAddress() {}

    /** The address, with http:// in front when no scheme was typed, or null when nothing was typed. */
    static String normalize(String typed) {
        String trimmed = typed == null ? "" : typed.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        URI uri = parse(trimmed.contains("://") ? trimmed : "http://" + trimmed);
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (THIS_DEVICE.matcher(host).matches()) {
            throw new InvalidBrandingException(
                    "On a phone, " + host + " is the phone itself. Fill in this PC's address on the network");
        }
        String port = uri.getPort() == -1 ? "" : ":" + uri.getPort();
        String address = uri.getScheme().toLowerCase(Locale.ROOT) + "://" + host + port;
        if (address.length() > MAX_LENGTH) {
            throw invalid();
        }
        return address;
    }

    private static URI parse(String address) {
        try {
            URI uri = new URI(address);
            boolean web = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
            boolean onlyHostAndPort = uri.getHost() != null
                    && uri.getUserInfo() == null
                    && (uri.getPath().isEmpty() || uri.getPath().equals("/"))
                    && uri.getQuery() == null
                    && uri.getFragment() == null;
            if (!web || !onlyHostAndPort || uri.getPort() == 0 || uri.getPort() > MAX_PORT) {
                throw invalid();
            }
            return uri;
        } catch (URISyntaxException exception) {
            throw invalid();
        }
    }

    private static InvalidBrandingException invalid() {
        return new InvalidBrandingException("Write the address like http://192.168.1.20, without anything after it");
    }
}
