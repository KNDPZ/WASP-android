package online.playy.wasp;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Connect to a user-entered URL without bypassing TLS or following cross-origin redirects. */
public final class ServerProbe {
    private ServerProbe() { }

    public static final class Result {
        public final boolean reachable;
        public final boolean waspDetected;
        public final String message;

        Result(boolean reachable, boolean waspDetected, String message) {
            this.reachable = reachable;
            this.waspDetected = waspDetected;
            this.message = message;
        }
    }

    public static Result check(String origin) {
        String address = origin;
        for (int redirect = 0; redirect <= 3; redirect++) {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(address).openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestProperty("User-Agent", "WASP-Android/0.1.0");
                connection.setRequestProperty("Accept", "text/html,application/xhtml+xml");
                connection.setRequestProperty("Accept-Encoding", "identity");
                int status = connection.getResponseCode();
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) return new Result(false, false, "The server redirected without a destination.");
                    String next = new URL(new URL(address), location).toExternalForm();
                    if (!ServerAddress.isAllowedNavigation(origin, next)) {
                        return new Result(false, false, "The server redirected to a different origin. Enter its final HTTPS address directly.");
                    }
                    address = next;
                    continue;
                }
                if (status < 200 || status >= 300) {
                    return new Result(false, false, "Server returned HTTP " + status + ". Check its address or access rules.");
                }
                ByteArrayOutputStream bytes = new ByteArrayOutputStream(32768);
                try (InputStream in = connection.getInputStream()) {
                    byte[] buffer = new byte[4096];
                    int total = 0;
                    int size;
                    while (total < 65536 && (size = in.read(buffer, 0, Math.min(buffer.length, 65536 - total))) != -1) {
                        bytes.write(buffer, 0, size);
                        total += size;
                    }
                }
                String html = new String(bytes.toByteArray(), StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
                boolean isWasp = html.contains("<title>wasp</title>")
                        || html.contains("wasp-icon.png")
                        || html.contains("/style.css?v=18.");
                return new Result(true, isWasp, isWasp ? "WASP server verified." : "Server reachable, but its page was not recognized as WASP.");
            } catch (javax.net.ssl.SSLException e) {
                return new Result(false, false, "TLS/SSL validation failed. Check the HTTPS certificate; insecure certificates are not accepted.");
            } catch (Exception e) {
                String detail = e.getMessage();
                return new Result(false, false, "Connection failed: " + (detail == null ? e.getClass().getSimpleName() : detail));
            } finally {
                if (connection != null) connection.disconnect();
            }
        }
        return new Result(false, false, "Too many redirects. Enter the server's final URL.");
    }
}
