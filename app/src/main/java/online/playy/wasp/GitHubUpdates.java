package online.playy.wasp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the Android app's public GitHub release metadata independently of the music server. */
final class GitHubUpdates {
    private static final String REPOSITORY = "KNDPZ/WASP-android";
    static final String RELEASES_URL = "https://github.com/" + REPOSITORY + "/releases";
    private static final String LATEST_API = "https://api.github.com/repos/" + REPOSITORY + "/releases/latest";
    private static final String DOWNLOAD_PATH = "/" + REPOSITORY + "/releases/download/";
    private static final Pattern VERSION = Pattern.compile("[vV]?([0-9]+)\\.([0-9]+)\\.([0-9]+)");
    private static final int MAX_RESPONSE_CHARS = 1_048_576;

    private GitHubUpdates() { }

    record Release(String version, String downloadUrl) { }

    /** Returns null when the repository has no published stable release. Run off the UI thread. */
    static Release latest() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(LATEST_API).openConnection();
        try {
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "WASP-Android");
            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) return null;
            if (status != HttpURLConnection.HTTP_OK) throw new IOException("GitHub returned HTTP " + status);

            StringBuilder body = new StringBuilder();
            try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                char[] buffer = new char[4096];
                int count;
                while ((count = reader.read(buffer)) != -1) {
                    if (body.length() + count > MAX_RESPONSE_CHARS) {
                        throw new IOException("GitHub release response is too large");
                    }
                    body.append(buffer, 0, count);
                }
            }
            return parseRelease(new JSONObject(body.toString()));
        } catch (JSONException e) {
            throw new IOException("GitHub returned invalid release metadata", e);
        } finally {
            connection.disconnect();
        }
    }

    private static Release parseRelease(JSONObject release) throws JSONException, IOException {
        String tag = release.getString("tag_name");
        if (!VERSION.matcher(tag).matches()) throw new IOException("Unsupported GitHub release tag");

        JSONArray assets = release.getJSONArray("assets");
        String downloadUrl = null;
        int apkCount = 0;
        for (int index = 0; index < assets.length(); index++) {
            JSONObject asset = assets.getJSONObject(index);
            String name = asset.optString("name");
            String url = asset.optString("browser_download_url");
            if (!"uploaded".equals(asset.optString("state"))
                    || !name.toLowerCase(Locale.ROOT).endsWith(".apk")
                    || !isReleaseAsset(url, tag, name)) continue;

            if (name.toLowerCase(Locale.ROOT).contains("universal")) return new Release(tag, url);
            downloadUrl = url;
            apkCount++;
        }
        // When several platform-specific APKs exist, let the user choose on the release page.
        return new Release(tag, apkCount == 1 ? downloadUrl : null);
    }

    private static boolean isReleaseAsset(String url, String tag, String name) {
        try {
            URI uri = new URI(url);
            String path = uri.getPath();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && "github.com".equalsIgnoreCase(uri.getHost())
                    && uri.getPort() == -1
                    && uri.getRawUserInfo() == null
                    && uri.getRawQuery() == null
                    && uri.getRawFragment() == null
                    && name.indexOf('/') < 0
                    && name.indexOf('\\') < 0
                    && path != null
                    && path.regionMatches(true, 0, DOWNLOAD_PATH, 0, DOWNLOAD_PATH.length())
                    && path.substring(DOWNLOAD_PATH.length()).equals(tag + "/" + name);
        } catch (URISyntaxException e) {
            return false;
        }
    }

    static boolean isNewer(String candidate, String installed) {
        if (candidate == null || installed == null) return false;
        Matcher next = VERSION.matcher(candidate);
        Matcher current = VERSION.matcher(installed);
        if (!next.matches() || !current.matches()) return false;
        for (int part = 1; part <= 3; part++) {
            int order = new BigInteger(next.group(part)).compareTo(new BigInteger(current.group(part)));
            if (order != 0) return order > 0;
        }
        return false;
    }
}
