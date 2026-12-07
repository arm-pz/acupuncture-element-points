package com.shuatlas.app;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * The whole app: a WebView that shows the site packed into assets/ (tools/build-app-assets.py).
 * Requests to https://shuatlas.com and to Google Fonts are answered from assets, so every page works
 * offline and keeps the same address, links, history and saved data as on the website. The routing
 * mirrors the Worker in tools/build-site.py.
 */
public class MainActivity extends Activity {
    private static final String SITE = "shuatlas.com";
    private static final String HOME = "https://" + SITE + "/";
    private static final String[] OTHER_HOSTS = {"www.shuatlas.com", "acu.caffeinity.com"};

    private final Map<String, String> routes = new HashMap<>();
    private final Map<String, String> redirects = new HashMap<>();
    private final Map<String, String> fontCss = new HashMap<>();
    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        loadTables();

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        web.setBackgroundColor(0xFF10131F);
        web.setWebViewClient(new SiteClient());

        // Android 15+ draws apps edge to edge: keep the page clear of the status bar, navigation bar,
        // camera cutout and keyboard.
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF10131F);
        root.addView(web);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        setContentView(root);

        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::goBack);
        }

        if (state == null || web.restoreState(state) == null) web.loadUrl(startUrl(getIntent()));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.getData() != null) web.loadUrl(startUrl(intent));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    // Android 12 and older only: from 13 on, back goes through the callback registered in onCreate.
    @Override
    @SuppressWarnings("deprecation")
    @SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        goBack();
    }

    private void goBack() {
        if (web.canGoBack()) web.goBack();
        else finish();
    }

    private String startUrl(Intent intent) {
        Uri data = intent.getData();
        if (data != null && isSite(data)) {
            String to = redirectFor(data);
            return to != null ? to : data.toString();
        }
        return HOME;
    }

    // ---- routing (mirrors the Worker) ----

    private static boolean isSite(Uri u) {
        String h = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
        if (h.equals(SITE)) return true;
        for (String o : OTHER_HOSTS) if (h.equals(o)) return true;
        return false;
    }

    private static String path(Uri u) {
        String p = u.getPath() == null ? "" : u.getPath().replaceAll("/+$", "");
        return p.isEmpty() ? "/" : p;
    }

    private String lookup(Map<String, String> m, String p) {
        String v = m.get(p);
        return v != null ? v : m.get(p.toLowerCase(Locale.ROOT));
    }

    /** Where a navigation to u should really go, or null to load it as is. */
    private String redirectFor(Uri u) {
        String p = path(u);
        String q = u.getEncodedQuery() == null ? "" : "?" + u.getEncodedQuery();
        String frag = u.getEncodedFragment() == null ? "" : "#" + u.getEncodedFragment();
        String to = null;
        if (p.equals("/index.html")) to = "/";
        else if (lookup(redirects, p) != null) to = lookup(redirects, p);
        else if (lookup(routes, p) == null) {
            String leaf = p.substring(p.lastIndexOf('/'));
            if (p.lastIndexOf('/') > 0 && leaf.endsWith(".html") && routes.containsKey(leaf)) to = leaf;
        }
        if (to == null && !SITE.equals(u.getHost())) to = p; // other hosts move to shuatlas.com
        return to == null ? null : "https://" + SITE + to + q + frag;
    }

    private WebResourceResponse serve(Uri u) {
        String host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
        if (host.equals("fonts.googleapis.com")) {
            String css = fontCss.get(u.toString());
            return css == null ? null : asset("fonts/" + css, "text/css", 200);
        }
        if (!isSite(u)) return null;
        String p = path(u);
        if (p.startsWith("/_fonts/")) return asset("fonts/" + p.substring(8), "font/woff2", 200);
        if (p.equals("/favicon.svg")) return asset("site/favicon.svg", "image/svg+xml", 200);
        String to = redirectFor(u);
        if (to != null) p = path(Uri.parse(to));
        String file = lookup(routes, p);
        if (file != null) return asset("site/pages/" + file, "text/html", 200);
        return asset("site/pages/404.html", "text/html", 404);
    }

    private WebResourceResponse asset(String name, String mime, int status) {
        try {
            InputStream in = getAssets().open(name);
            Map<String, String> headers = Collections.singletonMap("Access-Control-Allow-Origin", "*");
            return new WebResourceResponse(mime, "utf-8", status, status == 200 ? "OK" : "Not Found", headers, in);
        } catch (IOException e) {
            return null;
        }
    }

    private void loadTables() {
        try {
            JSONObject site = new JSONObject(readAsset("site/site.json"));
            copy(site.getJSONObject("routes"), routes);
            copy(site.getJSONObject("redirects"), redirects);
            copy(new JSONObject(readAsset("fonts/index.json")), fontCss);
        } catch (Exception e) {
            throw new IllegalStateException("Site assets are missing or broken", e);
        }
    }

    private static void copy(JSONObject o, Map<String, String> into) throws org.json.JSONException {
        for (Iterator<String> k = o.keys(); k.hasNext(); ) {
            String key = k.next();
            into.put(key, o.getString(key));
        }
    }

    private String readAsset(String name) throws IOException {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return b.toString("UTF-8");
        }
    }

    private class SiteClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
            return serve(req.getUrl());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
            return handleLink(view, req.getUrl());
        }

        // Android 6 and older only call this version.
        @Override
        @SuppressWarnings("deprecation")
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleLink(view, Uri.parse(url));
        }

        private boolean handleLink(WebView view, Uri u) {
            if (isSite(u)) {
                String to = redirectFor(u);
                if (to == null) return false;
                view.loadUrl(to);
                return true;
            }
            // References and other outside links open in the phone's browser.
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, u));
            } catch (ActivityNotFoundException ignored) {
            }
            return true;
        }
    }
}
