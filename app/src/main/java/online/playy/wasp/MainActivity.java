package online.playy.wasp;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.http.SslError;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.text.InputType;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** WASP's actual mobile web player in a small, server-first Android shell. */
public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(18, 18, 20);
    private static final int SURFACE = Color.rgb(29, 29, 31);
    private static final int ACCENT = Color.rgb(205, 244, 118);
    private static final int FG = Color.rgb(246, 246, 246);
    private static final int MUTED = Color.rgb(167, 167, 171);
    private static final int FILE_PICKER_REQUEST = 2001;
    private static final String PREFS = "wasp_android_prefs";
    private static final String PREF_SERVER = "server";
    private static final String PREF_HTTP = "explicit_http_optin";
    private static final String MOBILE_SETTINGS_URL = "wasp-android://mobile-settings";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private WebView webView;
    private FrameLayout webContainer;
    private LinearLayout errorPanel;
    private ValueCallback<Uri[]> fileCallback;
    private String serverOrigin;
    private boolean isConnected;
    private boolean activityDestroyed;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if (Build.VERSION.SDK_INT >= 28) getWindow().setNavigationBarDividerColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        installInsets(root);
        setContentView(root);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String saved = prefs.getString(PREF_SERVER, null);
        boolean allowsHttp = prefs.getBoolean(PREF_HTTP, false);
        if (saved != null && (saved.startsWith("https://") || (allowsHttp && saved.startsWith("http://")))) {
            openServer(saved);
        } else {
            showConnectionScreen(saved);
        }
    }

    private void installInsets(View view) {
        if (Build.VERSION.SDK_INT >= 30) {
            view.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        } else {
            view.setFitsSystemWindows(true);
        }
    }

    private int dp(float size) { return Math.round(size * getResources().getDisplayMetrics().density); }

    private GradientDrawable pill(int fill, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private TextView text(String value, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTextColor(BG);
        b.setBackground(pill(ACCENT, 18));
        b.setElevation(0);
        b.setMinHeight(dp(50));
        return b;
    }

    private void showConnectionScreen(String previous) {
        isConnected = false;
        if (webView != null) {
            webView.stopLoading();
            webContainer.removeView(webView);
            webView.destroy();
            webView = null;
            webContainer = null;
            errorPanel = null;
        }
        root.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        content.setPadding(dp(26), dp(26), dp(26), dp(26));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -1));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(96), dp(96));
        logoParams.bottomMargin = dp(6);
        content.addView(logo, logoParams);
        TextView title = text("WASP", 34, FG, true);
        content.addView(title);
        TextView tagline = text("Connect to your music server", 18, FG, true);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tagParams = new LinearLayout.LayoutParams(-1, -2);
        tagParams.topMargin = dp(18);
        content.addView(tagline, tagParams);
        TextView summary = text("Enter your own WASP server URL. The app will check the connection, then show the familiar WASP mobile player.", 14, MUTED, false);
        summary.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(-1, -2);
        summaryParams.topMargin = dp(12);
        summaryParams.bottomMargin = dp(24);
        content.addView(summary, summaryParams);

        EditText input = new EditText(this);
        input.setTextColor(FG);
        input.setHintTextColor(MUTED);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("https://your-wasp-server.example");
        input.setSelectAllOnFocus(true);
        input.setPadding(dp(15), dp(14), dp(15), dp(14));
        input.setBackground(pill(SURFACE, 16));
        if (previous != null) input.setText(previous);
        content.addView(input, new LinearLayout.LayoutParams(-1, dp(58)));

        CheckBox allowHttp = new CheckBox(this);
        allowHttp.setText("Allow insecure HTTP (local/private servers only)");
        allowHttp.setTextColor(MUTED);
        allowHttp.setTextSize(12);
        allowHttp.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        allowHttp.setChecked(getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(PREF_HTTP, false));
        LinearLayout.LayoutParams cbParams = new LinearLayout.LayoutParams(-1, -2);
        cbParams.topMargin = dp(10);
        content.addView(allowHttp, cbParams);

        Button connect = button("Connect to WASP");
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(52));
        buttonParams.topMargin = dp(18);
        content.addView(connect, buttonParams);

        ProgressBar spinner = new ProgressBar(this);
        spinner.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        spinner.setVisibility(View.GONE);
        LinearLayout.LayoutParams spinParams = new LinearLayout.LayoutParams(dp(30), dp(30));
        spinParams.gravity = Gravity.CENTER_HORIZONTAL;
        spinParams.topMargin = dp(12);
        content.addView(spinner, spinParams);
        TextView status = text("", 13, MUTED, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(8);
        content.addView(status, statusParams);

        TextView footer = text("No automatic public server • No bundled music • Your account stays on your chosen WASP server", 12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footParams = new LinearLayout.LayoutParams(-1, -2);
        footParams.topMargin = dp(30);
        content.addView(footer, footParams);

        connect.setOnClickListener(v -> {
            final String url;
            try { url = ServerAddress.normalize(input.getText().toString()); }
            catch (IllegalArgumentException ex) { status.setText(ex.getMessage()); status.setTextColor(Color.rgb(255, 156, 146)); return; }
            if (ServerAddress.isHttp(url) && !allowHttp.isChecked()) {
                status.setText("HTTPS is required unless you explicitly enable insecure HTTP.");
                status.setTextColor(Color.rgb(255, 156, 146));
                return;
            }
            Runnable start = () -> {
                connect.setEnabled(false);
                spinner.setVisibility(View.VISIBLE);
                status.setTextColor(MUTED);
                status.setText("Checking server connection…");
                executor.execute(() -> {
                    ServerProbe.Result probe = ServerProbe.check(url);
                    mainHandler.post(() -> {
                        if (activityDestroyed || root.getParent() == null || isConnected) return;
                        spinner.setVisibility(View.GONE);
                        connect.setEnabled(true);
                        status.setText(probe.message);
                        if (!probe.reachable) { status.setTextColor(Color.rgb(255, 156, 146)); return; }
                        Runnable accepted = () -> {
                            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                                .putString(PREF_SERVER, url)
                                .putBoolean(PREF_HTTP, allowHttp.isChecked() && ServerAddress.isHttp(url))
                                .apply();
                            openServer(url);
                        };
                        if (probe.waspDetected) {
                            accepted.run();
                        } else {
                            new AlertDialog.Builder(this)
                                .setTitle("WASP not confirmed")
                                .setMessage("The server responds, but its landing page did not identify itself as WASP. Continue only if you trust this server.")
                                .setPositiveButton("Open anyway", (d, which) -> accepted.run())
                                .setNegativeButton("Cancel", null)
                                .show();
                        }
                    });
                });
            };
            if (ServerAddress.isHttp(url)) {
                new AlertDialog.Builder(this)
                    .setTitle("Unencrypted connection")
                    .setMessage("HTTP exposes passwords, listening activity, and session cookies to the network. Do not sign in as an administrator. Use HTTPS whenever possible. Connect anyway?")
                    .setPositiveButton("Connect", (d, which) -> start.run())
                    .setNegativeButton("Cancel", null).show();
            } else start.run();
        });
    }

    private void openServer(String address) {
        serverOrigin = address;
        isConnected = true;
        root.removeAllViews();

        webContainer = new FrameLayout(this);
        root.addView(webContainer, new LinearLayout.LayoutParams(-1, 0, 1));
        webView = new WebView(this);
        webView.setBackgroundColor(BG);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        configureWebView();
        webContainer.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        createErrorPanel();
        webView.loadUrl(address);
    }

    private void showMobileSettings() {
        Dialog settings = new Dialog(this, android.R.style.Theme_Material_NoActionBar);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        installInsets(scroll);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(36), dp(24), dp(24));
        scroll.addView(content);
        content.addView(text(getString(R.string.mobile_settings), 28, FG, true));

        addSettingsHeading(content, "Server settings");
        content.addView(text(serverOrigin, 14, MUTED, false));
        Button change = button("Change server domain");
        change.setOnClickListener(v -> {
            settings.dismiss();
            showConnectionScreen(serverOrigin);
        });
        addSettingsButton(content, change);
        Button reload = button("Reload WASP");
        reload.setOnClickListener(v -> {
            settings.dismiss();
            if (webView != null) webView.reload();
        });
        addSettingsButton(content, reload);

        String version = installedVersion();
        addSettingsHeading(content, "App updates");
        content.addView(text("Current app version: " + version, 14, MUTED, false));
        Button update = button("Check for updates");
        TextView availableUpdate = text("", 14, MUTED, false);
        availableUpdate.setVisibility(View.GONE);
        update.setOnClickListener(v -> checkForAppUpdate(settings, update, availableUpdate, version));
        addSettingsButton(content, update);
        availableUpdate.setPadding(0, dp(8), 0, 0);
        content.addView(availableUpdate);
        Button releases = button("View GitHub releases");
        releases.setOnClickListener(v -> openExternal(Uri.parse(GitHubUpdates.RELEASES_URL)));
        addSettingsButton(content, releases);

        addSettingsHeading(content, "About");
        content.addView(text("Plays music from your chosen WASP server.", 14, MUTED, false));
        Button back = button("Back");
        back.setOnClickListener(v -> settings.dismiss());
        addSettingsButton(content, back);

        settings.setContentView(scroll);
        settings.show();
    }

    private void addSettingsButton(LinearLayout content, Button action) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(10);
        content.addView(action, params);
    }

    private void addSettingsHeading(LinearLayout content, String label) {
        TextView heading = text(label, 19, FG, true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(24);
        params.bottomMargin = dp(8);
        content.addView(heading, params);
    }

    private String installedVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            throw new IllegalStateException("Cannot read the installed WASP version", e);
        }
    }

    private void checkForAppUpdate(Dialog settings, Button update, TextView status, String version) {
        update.setEnabled(false);
        update.setText("Checking GitHub…");
        status.setVisibility(View.GONE);
        executor.execute(() -> {
            try {
                GitHubUpdates.Release latest = GitHubUpdates.latest();
                mainHandler.post(() -> {
                    if (activityDestroyed || !settings.isShowing()) return;
                    update.setEnabled(true);
                    update.setText("Check for updates");
                    if (latest == null || !GitHubUpdates.isNewer(latest.version(), version)) {
                        String message = latest == null ? "No stable release is published yet." : "You have the latest version.";
                        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    status.setVisibility(View.VISIBLE);
                    if (latest.downloadUrl() == null) {
                        status.setText(getString(R.string.update_choose_release, latest.version()));
                    } else {
                        status.setText(getString(R.string.update_available, latest.version()));
                        update.setText("Update app");
                        update.setOnClickListener(v -> openExternal(Uri.parse(latest.downloadUrl())));
                    }
                });
            } catch (IOException e) {
                mainHandler.post(() -> {
                    if (activityDestroyed || !settings.isShowing()) return;
                    update.setEnabled(true);
                    update.setText("Check for updates");
                    android.widget.Toast.makeText(this, "Could not check GitHub. Try again.", android.widget.Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private boolean isCurrentServerPage(WebView view, String url) {
        return view == webView && url != null && ServerAddress.isAllowedNavigation(serverOrigin, url);
    }

    private void applyMobileSidebar(WebView view) {
        // Keep the server's own branding and credits, including its choice to hide empty credits.
        String script = """
            (() => {
                const sidebar = document.getElementById('mobileNav');
                const nav = sidebar && sidebar.querySelector('#nav');
                if (!nav || !sidebar.querySelector('#sidebarFooter')
                        || document.getElementById('wasp-android-mobile-sidebar')) return;

                const style = document.createElement('style');
                style.id = 'wasp-android-mobile-sidebar';
                style.textContent = `
                    #wasp-android-mobile-settings { color: var(--text, #eee); }
                    #wasp-android-mobile-settings .nav-icon-frame { font-size: 30px; line-height: 1; }
                    @media (max-width: 760px) {
                        body.mobile-nav-open #mobileNav {
                            bottom: calc(var(--ph, 155px) + 24px);
                        }
                        #mobileNav #nav { gap: 6px 5px; padding-bottom: 10px; }
                        #mobileNav #nav .nav-item { min-height: 76px; }
                        #mobileNav #brand { flex: none; margin: 0; }
                        #mobileNav #brand .brand-image { display: block; }
                        #mobileNav #brand:has(.brand-image) .mini-brand-icon { display: none; }
                        #mobileNav #sidebarFooter { flex: none; }
                        body.mobile-nav-open #mobileNav #sidebarCredits:not([hidden]) {
                            display: block !important;
                        }
                    }
                    `;
                document.head.append(style);
                const settings = document.createElement('a');
                settings.id = 'wasp-android-mobile-settings';
                settings.className = 'nav-item';
                settings.href = __SETTINGS_URL__;
                const icon = document.createElement('span');
                icon.className = 'nav-icon-frame';
                icon.setAttribute('aria-hidden', 'true');
                icon.textContent = '⚙︎';
                const label = document.createElement('span');
                label.className = 'nav-label';
                label.textContent = __SETTINGS_LABEL__;
                settings.append(icon, label);
                // WASP can rebuild the navigation links after loading session data.
                new MutationObserver(() => {
                    if (settings.parentNode !== nav) nav.append(settings);
                }).observe(nav, { childList: true });
                nav.append(settings);
            })();
            """
            .replace("__SETTINGS_URL__", org.json.JSONObject.quote(MOBILE_SETTINGS_URL))
            .replace("__SETTINGS_LABEL__", org.json.JSONObject.quote(getString(R.string.settings)));
        view.evaluateJavascript(script, null);
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);         // WASP is a JavaScript-driven SPA.
        settings.setDomStorageEnabled(true);         // WASP session / client settings.
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false); // Continuous next-track playback.
        settings.setAllowFileAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setAllowContentAccess(true);        // User-selected upload content:// URI.
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setGeolocationEnabled(false);
        if (Build.VERSION.SDK_INT >= 26) settings.setSafeBrowsingEnabled(true);
        settings.setUserAgentString(settings.getUserAgentString() + " WASPAndroid/" + installedVersion());
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false);

        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                Uri link = request.getUrl();
                if (MOBILE_SETTINGS_URL.equals(link.toString())) {
                    if (request.hasGesture() && isCurrentServerPage(view, view.getUrl())) showMobileSettings();
                    return true;
                }
                String scheme = link.getScheme();
                if ("blob".equalsIgnoreCase(scheme)) return false;
                if (ServerAddress.isAllowedNavigation(serverOrigin, link.toString())) return false;
                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)
                        || "mailto".equalsIgnoreCase(scheme) || "tel".equalsIgnoreCase(scheme)) {
                    openExternal(link);
                }
                return true;
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (errorPanel != null && errorPanel.getVisibility() == View.VISIBLE) return;
                if (isCurrentServerPage(view, url)) {
                    applyMobileSidebar(view);
                    CookieManager.getInstance().flush();
                }
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError error) {
                if (req.isForMainFrame()) showWebError("This server could not be reached. Check your connection and try again.");
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest req, WebResourceResponse response) {
                if (req.isForMainFrame() && response.getStatusCode() >= 400) {
                    showWebError("Server returned HTTP " + response.getStatusCode() + ".");
                }
            }
            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel(); // Never override invalid TLS certificates.
                showWebError("HTTPS certificate validation failed. Fix the server certificate.");
            }
            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                // Android killed the renderer; rebuild from the saved server instead of crashing.
                String saved = serverOrigin;
                if (webView != null) {
                    webContainer.removeView(webView);
                    webView.destroy();
                    webView = null;
                    webContainer = null;
                }
                showConnectionScreen(saved);
                return true;
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try {
                    startActivityForResult(params.createIntent(), FILE_PICKER_REQUEST);
                    return true;
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    cb.onReceiveValue(null);
                    new AlertDialog.Builder(MainActivity.this).setMessage("No file picker is installed on this device.")
                        .setPositiveButton("OK", null).show();
                    return true;
                }
            }
            @Override public void onPermissionRequest(PermissionRequest request) {
                // Streaming audio does not require microphone, camera, or WebRTC capture.
                mainHandler.post(request::deny);
            }
        });
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            Uri link = Uri.parse(url);
            if (!"https".equalsIgnoreCase(link.getScheme()) && !"http".equalsIgnoreCase(link.getScheme())) return;
            // Android 8/9 storage permissions are not requested. Use the browser on those devices.
            if (Build.VERSION.SDK_INT < 29) { openExternal(link); return; }
            try {
                DownloadManager.Request req = new DownloadManager.Request(link);
                req.setMimeType(mimeType);
                req.addRequestHeader("User-Agent", userAgent);
                String cookies = CookieManager.getInstance().getCookie(url);
                if (cookies != null && ServerAddress.isAllowedNavigation(serverOrigin, url)) req.addRequestHeader("Cookie", cookies);
                String filename = URLUtil.guessFileName(url, contentDisposition, mimeType);
                req.setTitle(filename);
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename);
                DownloadManager downloads = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                downloads.enqueue(req);
            } catch (Exception e) {
                openExternal(link);
            }
        });
    }

    private void createErrorPanel() {
        errorPanel = new LinearLayout(this);
        errorPanel.setOrientation(LinearLayout.VERTICAL);
        errorPanel.setGravity(Gravity.CENTER);
        errorPanel.setPadding(dp(24), dp(24), dp(24), dp(24));
        errorPanel.setBackgroundColor(BG);
        errorPanel.setVisibility(View.GONE);
        webContainer.addView(errorPanel, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showWebError(String message) {
        if (errorPanel == null) return;
        errorPanel.removeAllViews();
        TextView headline = text("Unable to load WASP", 20, FG, true);
        headline.setGravity(Gravity.CENTER);
        errorPanel.addView(headline);
        TextView detail = text(message, 14, MUTED, false);
        detail.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(20);
        errorPanel.addView(detail, lp);
        Button retry = button("Try again");
        errorPanel.addView(retry, new LinearLayout.LayoutParams(-1, dp(50)));
        retry.setOnClickListener(v -> {
            errorPanel.setVisibility(View.GONE);
            if (webView != null) webView.loadUrl(serverOrigin);
        });
        Button change = button("Change server");
        change.setTextColor(FG);
        change.setBackground(pill(SURFACE, 18));
        LinearLayout.LayoutParams changeParams = new LinearLayout.LayoutParams(-1, dp(50));
        changeParams.topMargin = dp(12);
        errorPanel.addView(change, changeParams);
        change.setOnClickListener(v -> showConnectionScreen(serverOrigin));
        errorPanel.setVisibility(View.VISIBLE);
    }

    private void openExternal(Uri link) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, link).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException e) {
            new AlertDialog.Builder(this).setMessage("No app is installed to open this link.")
                .setPositiveButton("OK", null).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_PICKER_REQUEST && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            fileCallback = null;
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        if (isConnected) {
            new AlertDialog.Builder(this).setTitle("Close WASP?")
                .setMessage("Leaving the app may stop playback.")
                .setPositiveButton("Close", (d, which) -> finish())
                .setNegativeButton("Stay", null).show();
        } else {
            String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_SERVER, null);
            if (saved != null) openServer(saved);
            else super.onBackPressed();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
        // Avoid webView.onPause() here; it can interrupt audio when switching apps.
    }

    @Override protected void onDestroy() {
        activityDestroyed = true;
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        if (webView != null) { webView.destroy(); webView = null; }
        executor.shutdownNow();
        super.onDestroy();
    }
}
