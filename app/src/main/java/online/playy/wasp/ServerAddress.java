package online.playy.wasp;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Pure Java URL rules; deliberately keeps default server selection empty. */
public final class ServerAddress {
    private ServerAddress() { }

    public static String normalize(String input) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter your WASP server address.");
        }
        String raw = input.trim();
        if (!raw.contains("://")) raw = "https://" + raw;
        try {
            URI inputUri = new URI(raw);
            String scheme = inputUri.getScheme() == null ? "" : inputUri.getScheme().toLowerCase(Locale.ROOT);
            if (!"https".equals(scheme) && !"http".equals(scheme)) {
                throw new IllegalArgumentException("Only https:// and http:// server addresses are supported.");
            }
            if (inputUri.getHost() == null || inputUri.getHost().isEmpty()) {
                throw new IllegalArgumentException("Enter a valid server hostname or IP address.");
            }
            if (inputUri.getRawUserInfo() != null) {
                throw new IllegalArgumentException("Do not put passwords in the server URL.");
            }
            int port = inputUri.getPort();
            if (port > 65535 || port == 0) {
                throw new IllegalArgumentException("The server port must be between 1 and 65535.");
            }
            URI normalized = new URI(scheme, null, inputUri.getHost().toLowerCase(Locale.ROOT), port, "/", null, null);
            return normalized.toASCIIString();
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("That server address is not valid.");
        }
    }

    public static boolean isHttp(String url) {
        return url != null && url.startsWith("http://");
    }

    /** Main-frame links off this origin should open in the device browser. */
    public static boolean isAllowedNavigation(String origin, String candidate) {
        try {
            URI expected = new URI(origin);
            URI next = new URI(candidate);
            if (next.getHost() == null || !next.getHost().equalsIgnoreCase(expected.getHost())) return false;
            String from = expected.getScheme().toLowerCase(Locale.ROOT);
            String to = next.getScheme().toLowerCase(Locale.ROOT);
            if (!to.equals(from) && !(from.equals("http") && to.equals("https"))) return false;
            return effectivePort(expected) == effectivePort(next)
                    || (from.equals("http") && to.equals("https") && effectivePort(expected) == 80 && effectivePort(next) == 443);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static int effectivePort(URI uri) {
        if (uri.getPort() >= 0) return uri.getPort();
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }
}
