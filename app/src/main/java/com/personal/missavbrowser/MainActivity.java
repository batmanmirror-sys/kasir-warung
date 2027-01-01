package com.personal.missavbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String HOME_URL = "https://missav.ws/dm252/id";
    private static final int BG = Color.rgb(12, 13, 17);
    private static final int SURFACE = Color.rgb(25, 27, 34);
    private static final int ACCENT = Color.rgb(232, 54, 91);

    private FrameLayout root;
    private LinearLayout appShell;
    private LinearLayout topBar;
    private LinearLayout webToolbar;
    private TextView pageTitle;
    private ProgressBar progress;
    private Button backButton;
    private Button forwardButton;
    private WebView webView;
    private View homeScreen;
    private View webScreen;
    private View errorPanel;
    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private int previousSystemUi;
    private boolean isVideoFullscreen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.BLACK);
        buildLayout();
        configureWebView();

        if (savedInstanceState != null && webView.restoreState(savedInstanceState) != null) {
            showWebScreen();
        } else {
            showHomeScreen();
        }
    }

    private void buildLayout() {
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        appShell = new LinearLayout(this);
        appShell.setOrientation(LinearLayout.VERTICAL);
        appShell.setBackgroundColor(BG);

        topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(20), dp(12), dp(20), dp(12));
        topBar.setBackgroundColor(BG);

        TextView brand = new TextView(this);
        brand.setText("MISSAV");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(22);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        TextView subtitle = new TextView(this);
        subtitle.setText("PERSONAL PLAYER");
        subtitle.setTextColor(Color.rgb(150, 153, 164));
        subtitle.setTextSize(9);
        subtitle.setLetterSpacing(0.16f);

        LinearLayout brandStack = new LinearLayout(this);
        brandStack.setOrientation(LinearLayout.VERTICAL);
        brandStack.addView(brand);
        brandStack.addView(subtitle);
        topBar.addView(brandStack, new LinearLayout.LayoutParams(0, -2, 1));

        Button menu = makeButton("⋮", "Pengaturan");
        menu.setOnClickListener(v -> showMenu());
        topBar.addView(menu, new LinearLayout.LayoutParams(dp(44), dp(44)));

        FrameLayout content = new FrameLayout(this);
        homeScreen = buildHomeScreen();
        webScreen = buildWebScreen();
        content.addView(homeScreen, new FrameLayout.LayoutParams(-1, -1));
        content.addView(webScreen, new FrameLayout.LayoutParams(-1, -1));
        webScreen.setVisibility(View.GONE);

        appShell.addView(topBar);
        appShell.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(appShell, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private View buildHomeScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(24));
        page.setBackgroundColor(BG);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("YOUR PRIVATE STREAMING SPACE");
        eyebrow.setTextColor(ACCENT);
        eyebrow.setTextSize(10);
        eyebrow.setLetterSpacing(0.12f);

        TextView heading = new TextView(this);
        heading.setText("Semua tontonan\ndalam satu tempat.");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(29);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setPadding(0, dp(12), 0, dp(10));

        TextView description = new TextView(this);
        description.setText("Buka MISSAV langsung dari aplikasi. Riwayat navigasi dan sesi situs disimpan oleh WebView pada perangkat ini.");
        description.setTextColor(Color.rgb(174, 177, 188));
        description.setTextSize(14);
        description.setLineSpacing(dp(4), 1f);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(22), dp(20), dp(22));
        hero.setBackgroundColor(SURFACE);
        hero.setElevation(dp(2));

        TextView badge = new TextView(this);
        badge.setText("MISSAV  •  WEB PLAYER");
        badge.setTextColor(ACCENT);
        badge.setTextSize(11);
        badge.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        TextView cardTitle = new TextView(this);
        cardTitle.setText("Lanjut ke situs");
        cardTitle.setTextColor(Color.WHITE);
        cardTitle.setTextSize(20);
        cardTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        cardTitle.setPadding(0, dp(12), 0, dp(6));

        TextView cardInfo = new TextView(this);
        cardInfo.setText("Koneksi VPN mungkin diperlukan, tergantung jaringan yang digunakan. Pemeriksaan keamanan Cloudflare tetap ditangani oleh situs.");
        cardInfo.setTextColor(Color.rgb(174, 177, 188));
        cardInfo.setTextSize(12);
        cardInfo.setLineSpacing(dp(3), 1f);

        Button open = makePrimaryButton("BUKA MISSAV");
        open.setOnClickListener(v -> {
            showWebScreen();
            if (webView.getUrl() == null || webView.getUrl().isEmpty()) webView.loadUrl(HOME_URL);
        });

        hero.addView(badge);
        hero.addView(cardTitle);
        hero.addView(cardInfo);
        hero.addView(open, new LinearLayout.LayoutParams(-1, dp(50)));

        TextView footer = new TextView(this);
        footer.setText("Aplikasi independen • bukan aplikasi resmi penyedia situs");
        footer.setTextColor(Color.rgb(112, 115, 126));
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(18), 0, 0);

        page.addView(eyebrow);
        page.addView(heading);
        page.addView(description);
        page.addView(hero, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams heroParams = (LinearLayout.LayoutParams) hero.getLayoutParams();
        heroParams.topMargin = dp(30);
        hero.setLayoutParams(heroParams);
        page.addView(footer);
        return page;
    }

    private View buildWebScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);

        webToolbar = new LinearLayout(this);
        webToolbar.setGravity(Gravity.CENTER_VERTICAL);
        webToolbar.setPadding(dp(8), dp(4), dp(8), dp(4));
        webToolbar.setBackgroundColor(SURFACE);

        Button appHome = makeButton("⌂", "Beranda aplikasi");
        backButton = makeButton("‹", "Kembali");
        forwardButton = makeButton("›", "Maju");
        Button reload = makeButton("⟳", "Muat ulang");
        pageTitle = new TextView(this);
        pageTitle.setText("MISSAV");
        pageTitle.setTextColor(Color.WHITE);
        pageTitle.setTextSize(12);
        pageTitle.setSingleLine(true);
        pageTitle.setGravity(Gravity.CENTER_VERTICAL);
        pageTitle.setPadding(dp(8), 0, dp(8), 0);

        webToolbar.addView(appHome, new LinearLayout.LayoutParams(dp(42), dp(42)));
        webToolbar.addView(backButton, new LinearLayout.LayoutParams(dp(42), dp(42)));
        webToolbar.addView(forwardButton, new LinearLayout.LayoutParams(dp(42), dp(42)));
        webToolbar.addView(pageTitle, new LinearLayout.LayoutParams(0, dp(42), 1));
        webToolbar.addView(reload, new LinearLayout.LayoutParams(dp(42), dp(42)));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));

        webView = new WebView(this);
        page.addView(webToolbar);
        page.addView(progress, new LinearLayout.LayoutParams(-1, dp(2)));
        page.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1));

        appHome.setOnClickListener(v -> showHomeScreen());
        backButton.setOnClickListener(v -> goBack());
        forwardButton.setOnClickListener(v -> {
            if (webView.canGoForward()) webView.goForward();
            updateNavigationButtons();
        });
        reload.setOnClickListener(v -> webView.reload());

        errorPanel = buildErrorPanel();
        errorPanel.setVisibility(View.GONE);
        page.addView(errorPanel, new LinearLayout.LayoutParams(-1, -1));
        return page;
    }

    private View buildErrorPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(28), dp(24), dp(28), dp(24));
        panel.setBackgroundColor(BG);
        TextView heading = new TextView(this);
        heading.setText("Halaman belum bisa dibuka");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(18);
        heading.setGravity(Gravity.CENTER);
        TextView detail = new TextView(this);
        detail.setText("Periksa koneksi atau VPN, lalu coba lagi.");
        detail.setTextColor(Color.LTGRAY);
        detail.setTextSize(13);
        detail.setGravity(Gravity.CENTER);
        detail.setPadding(0, dp(10), 0, dp(18));
        Button retry = makePrimaryButton("COBA LAGI");
        retry.setOnClickListener(v -> {
            panel.setVisibility(View.GONE);
            webView.reload();
        });
        panel.addView(heading);
        panel.addView(detail);
        panel.addView(retry, new LinearLayout.LayoutParams(-1, dp(48)));
        return panel;
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                errorPanel.setVisibility(View.GONE);
                pageTitle.setText("Memuat…");
                progress.setVisibility(View.VISIBLE);
            }
            @Override
            public void onPageFinished(WebView view, String url) {
                String title = view.getTitle();
                pageTitle.setText(isSecurityCheckTitle(title) ? "Pemeriksaan keamanan…" :
                    (title == null || title.trim().isEmpty() ? "MISSAV" : title));
                progress.setVisibility(View.GONE);
                // Persist cookies after each completed navigation. Cloudflare may set
                // session cookies during its challenge; the app does not bypass it.
                CookieManager.getInstance().flush();
                updateNavigationButtons();
            }
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    progress.setVisibility(View.GONE);
                    errorPanel.setVisibility(View.VISIBLE);
                    pageTitle.setText("Koneksi bermasalah");
                }
            }
            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request,
                                            android.webkit.WebResourceResponse response) {
                if (request.isForMainFrame() && response.getStatusCode() >= 500) {
                    errorPanel.setVisibility(View.VISIBLE);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int value) {
                progress.setProgress(value);
                progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE);
            }
            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (isSecurityCheckTitle(title)) {
                    pageTitle.setText("Pemeriksaan keamanan…");
                } else if (title != null && !title.trim().isEmpty()) {
                    pageTitle.setText(title);
                }
            }
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreenView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullscreenView = view;
                fullscreenCallback = callback;
                isVideoFullscreen = true;
                previousSystemUi = getWindow().getDecorView().getSystemUiVisibility();
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                appShell.setVisibility(View.GONE);
                root.addView(view, new FrameLayout.LayoutParams(-1, -1));
            }
            @Override
            public void onHideCustomView() {
                exitVideoFullscreen();
            }
        });
    }

    private boolean isSecurityCheckTitle(String title) {
        if (title == null) return false;
        String normalized = title.toLowerCase(java.util.Locale.ROOT);
        return normalized.contains("just a moment")
            || normalized.contains("checking your browser")
            || normalized.contains("checking if the site")
            || normalized.contains("verify you are human")
            || normalized.contains("security check");
    }

    private void showHomeScreen() {
        homeScreen.setVisibility(View.VISIBLE);
        webScreen.setVisibility(View.GONE);
        topBar.setVisibility(View.VISIBLE);
    }

    private void showWebScreen() {
        homeScreen.setVisibility(View.GONE);
        webScreen.setVisibility(View.VISIBLE);
        topBar.setVisibility(View.GONE);
        updateNavigationButtons();
    }

    private void exitVideoFullscreen() {
        if (fullscreenView == null) return;
        root.removeView(fullscreenView);
        fullscreenView = null;
        isVideoFullscreen = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(previousSystemUi);
        appShell.setVisibility(View.VISIBLE);
        if (fullscreenCallback != null) fullscreenCallback.onCustomViewHidden();
        fullscreenCallback = null;
    }

    private void showMenu() {
        String[] items = {"Buka MISSAV", "Buka halaman saat ini di browser", "Bersihkan cache"};
        new AlertDialog.Builder(this).setTitle("MISSAV").setItems(items, (dialog, which) -> {
            if (which == 0) {
                showWebScreen();
                if (webView.getUrl() == null || webView.getUrl().isEmpty()) webView.loadUrl(HOME_URL);
            } else if (which == 1) {
                String url = webView.getUrl();
                if (url != null) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                    catch (Exception e) { Toast.makeText(this, "Browser tidak tersedia.", Toast.LENGTH_SHORT).show(); }
                }
            } else if (which == 2) {
                webView.clearCache(true);
                Toast.makeText(this, "Cache dibersihkan. Cookie dan sesi tidak dihapus.", Toast.LENGTH_SHORT).show();
                webView.reload();
            }
        }).setNegativeButton("Tutup", null).show();
    }

    private void goBack() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else showHomeScreen();
        updateNavigationButtons();
    }

    private void updateNavigationButtons() {
        if (webView == null) return;
        if (backButton != null) {
            backButton.setEnabled(webView.canGoBack());
            backButton.setAlpha(webView.canGoBack() ? 1f : 0.4f);
        }
        if (forwardButton != null) {
            forwardButton.setEnabled(webView.canGoForward());
            forwardButton.setAlpha(webView.canGoForward() ? 1f : 0.4f);
        }
    }

    private Button makeButton(String label, String description) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(21);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(0, 0, 0, 0);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));
        button.setContentDescription(description);
        return button;
    }

    private Button makePrimaryButton(String label) {
        Button button = makeButton(label, label);
        button.setTextSize(13);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setLetterSpacing(0.06f);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onBackPressed() {
        if (isVideoFullscreen) {
            exitVideoFullscreen();
        } else if (webScreen.getVisibility() == View.VISIBLE) {
            goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (webView != null) webView.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onPause() {
        // Flush the WebView cookie store when the app leaves the foreground.
        if (webView != null) CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onStop() {
        if (webView != null) CookieManager.getInstance().flush();
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}