package com.personal.missavbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.SafeBrowsingResponse;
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

    private FrameLayout root;
    private LinearLayout page;
    private LinearLayout toolbar;
    private TextView pageTitle;
    private ProgressBar progress;
    private Button backButton;
    private Button forwardButton;
    private WebView webView;
    private View errorPanel;
    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private int previousSystemUi;
    private int previousOrientation;
    private boolean isVideoFullscreen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(18, 18, 18));
        getWindow().setNavigationBarColor(Color.BLACK);
        buildLayout();
        configureWebView();

        if (savedInstanceState != null && webView.restoreState(savedInstanceState) != null) {
            // Restore the previous page and navigation history.
        } else {
            webView.loadUrl(HOME_URL);
        }
        updateNavigationButtons();
    }

    private void buildLayout() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);

        toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(5), dp(4), dp(5), dp(4));
        toolbar.setBackgroundColor(Color.rgb(24, 24, 24));

        Button home = makeButton("⌂", "Beranda");
        backButton = makeButton("‹", "Kembali");
        forwardButton = makeButton("›", "Maju");
        Button reload = makeButton("⟳", "Muat ulang");
        Button menu = makeButton("⋮", "Menu");

        toolbar.addView(home, new LinearLayout.LayoutParams(0, dp(44), 1));
        toolbar.addView(backButton, new LinearLayout.LayoutParams(0, dp(44), 1));
        toolbar.addView(forwardButton, new LinearLayout.LayoutParams(0, dp(44), 1));
        toolbar.addView(reload, new LinearLayout.LayoutParams(0, dp(44), 1));
        toolbar.addView(menu, new LinearLayout.LayoutParams(0, dp(44), 1));

        pageTitle = new TextView(this);
        pageTitle.setText("MISSAV");
        pageTitle.setTextColor(Color.WHITE);
        pageTitle.setTextSize(12);
        pageTitle.setSingleLine(true);
        pageTitle.setGravity(Gravity.CENTER_VERTICAL);
        pageTitle.setPadding(dp(12), 0, dp(12), 0);
        pageTitle.setBackgroundColor(Color.rgb(35, 35, 35));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(220, 40, 70)));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(65, 65, 65)));

        webView = new WebView(this);
        page.addView(toolbar);
        page.addView(pageTitle, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(28)));
        page.addView(progress, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));
        page.addView(webView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(page, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        errorPanel = buildErrorPanel();
        errorPanel.setVisibility(View.GONE);
        root.addView(errorPanel, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);

        home.setOnClickListener(v -> webView.loadUrl(HOME_URL));
        backButton.setOnClickListener(v -> goBack());
        forwardButton.setOnClickListener(v -> {
            if (webView.canGoForward()) webView.goForward();
            updateNavigationButtons();
        });
        reload.setOnClickListener(v -> webView.reload());
        menu.setOnClickListener(v -> showMenu());
    }

    private View buildErrorPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(28), dp(24), dp(28), dp(24));
        panel.setBackgroundColor(Color.rgb(18, 18, 18));

        TextView heading = new TextView(this);
        heading.setText("Halaman belum bisa dibuka");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(18);
        heading.setGravity(Gravity.CENTER);

        TextView detail = new TextView(this);
        detail.setText("Periksa koneksi internet, lalu coba muat ulang.");
        detail.setTextColor(Color.LTGRAY);
        detail.setTextSize(14);
        detail.setGravity(Gravity.CENTER);
        detail.setPadding(0, dp(10), 0, dp(18));

        Button retry = makeButton("Coba lagi", "Muat ulang halaman");
        retry.setOnClickListener(v -> {
            panel.setVisibility(View.GONE);
            webView.reload();
        });

        panel.addView(heading);
        panel.addView(detail);
        panel.addView(retry, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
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
                // Keep normal site navigation inside this dedicated browser.
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                errorPanel.setVisibility(View.GONE);
                pageTitle.setText("Memuat halaman…");
                progress.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                String title = view.getTitle();
                pageTitle.setText(title == null || title.trim().isEmpty() ? "MISSAV" : title);
                progress.setVisibility(View.GONE);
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
                if (title != null && !title.trim().isEmpty()) pageTitle.setText(title);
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
                previousOrientation = getRequestedOrientation();
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                toolbar.setVisibility(View.GONE);
                pageTitle.setVisibility(View.GONE);
                progress.setVisibility(View.GONE);
                root.addView(view, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            }

            @Override
            public void onHideCustomView() {
                exitVideoFullscreen();
            }
        });
    }

    private void exitVideoFullscreen() {
        if (fullscreenView == null) return;
        root.removeView(fullscreenView);
        fullscreenView = null;
        isVideoFullscreen = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(previousSystemUi);
        setRequestedOrientation(previousOrientation);
        toolbar.setVisibility(View.VISIBLE);
        pageTitle.setVisibility(View.VISIBLE);
        if (fullscreenCallback != null) fullscreenCallback.onCustomViewHidden();
        fullscreenCallback = null;
    }

    private void showMenu() {
        String[] items = {"Kembali ke halaman awal", "Buka di browser lain", "Bersihkan cache"};
        new AlertDialog.Builder(this)
            .setTitle("MISSAV")
            .setItems(items, (dialog, which) -> {
                if (which == 0) {
                    webView.loadUrl(HOME_URL);
                } else if (which == 1) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(webView.getUrl())));
                    } catch (Exception e) {
                        Toast.makeText(this, "Tidak ada browser yang tersedia.", Toast.LENGTH_SHORT).show();
                    }
                } else if (which == 2) {
                    webView.clearCache(true);
                    Toast.makeText(this, "Cache halaman dibersihkan. Data login tidak dihapus.", Toast.LENGTH_SHORT).show();
                    webView.reload();
                }
            })
            .setNegativeButton("Tutup", null)
            .show();
    }

    private void goBack() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else if (webView != null) {
            webView.loadUrl(HOME_URL);
        }
        updateNavigationButtons();
    }

    private void updateNavigationButtons() {
        if (webView == null) return;
        if (backButton != null) backButton.setEnabled(webView.canGoBack());
        if (forwardButton != null) forwardButton.setEnabled(webView.canGoForward());
        if (backButton != null) backButton.setAlpha(webView.canGoBack() ? 1f : 0.45f);
        if (forwardButton != null) forwardButton.setAlpha(webView.canGoForward() ? 1f : 0.45f);
    }

    private Button makeButton(String label, String description) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(22);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(0, 0, 0, 0);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(24, 24, 24)));
        button.setContentDescription(description);
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void goBackFromSystem() {
        if (isVideoFullscreen) {
            exitVideoFullscreen();
        } else if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onBackPressed() {
        goBackFromSystem();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (webView != null) webView.saveState(outState);
        super.onSaveInstanceState(outState);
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
