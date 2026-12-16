package com.onlinekaraoke.remote;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class MainActivity extends Activity {
    private static final String PREFS = "online_karaoke_remote";
    private static final String LAST_URL = "last_tv_url";
    private static final int BG = Color.rgb(14, 14, 17);
    private static final int ACCENT = Color.rgb(255, 122, 69);

    private FrameLayout root;
    private WebView webView;
    private TextView scanButton;
    private String tvUrl = "";
    private static final int CAMERA_PERMISSION_REQUEST = 7101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setSystemUiVisibility(0);

        tvUrl = getSharedPreferences(PREFS, MODE_PRIVATE).getString(LAST_URL, "");
        buildScreen();

        if (savedInstanceState != null && webView != null) {
            webView.restoreState(savedInstanceState);
        } else if (isValidTvUrl(tvUrl)) {
            openTv(tvUrl);
        }
    }

    private void buildScreen() {
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        webView = new WebView(this);
        webView.setBackgroundColor(BG);
        webView.setVisibility(View.GONE);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        CookieManager.getInstance().setAcceptCookie(true);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleNavigation(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleNavigation(Uri.parse(url));
            }
        });

        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView welcomeTitle = new TextView(this);
        welcomeTitle.setText("ONLINE KARAOKE");
        welcomeTitle.setTextColor(Color.WHITE);
        welcomeTitle.setTextSize(24);
        welcomeTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        welcomeTitle.setGravity(Gravity.CENTER);

        TextView welcomeInfo = new TextView(this);
        welcomeInfo.setText("Quét mã QR đang hiển thị trên màn hình TV\nđể kết nối và điều khiển karaoke.");
        welcomeInfo.setTextColor(Color.LTGRAY);
        welcomeInfo.setTextSize(15);
        welcomeInfo.setGravity(Gravity.CENTER);
        welcomeInfo.setLineSpacing(dp(5), 1f);

        TextView startScan = makeButton("QUÉT MÃ QR ĐỂ KẾT NỐI");
        startScan.setOnClickListener(v -> scanQr());

        LinearLayout welcome = new LinearLayout(this);
        welcome.setOrientation(LinearLayout.VERTICAL);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(dp(28), dp(24), dp(28), dp(24));
        welcome.addView(welcomeTitle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        infoParams.topMargin = dp(16);
        welcome.addView(welcomeInfo, infoParams);
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        buttonParams.topMargin = dp(28);
        welcome.addView(startScan, buttonParams);
        root.addView(welcome, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        welcome.setTag("welcome");

        scanButton = new TextView(this);
        scanButton.setText("▦  QR");
        scanButton.setTextColor(Color.WHITE);
        scanButton.setTextSize(13);
        scanButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        scanButton.setGravity(Gravity.CENTER);
        scanButton.setPadding(dp(12), 0, dp(12), 0);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(ACCENT);
        pill.setCornerRadius(dp(22));
        scanButton.setBackground(pill);
        scanButton.setElevation(dp(8));
        scanButton.setOnClickListener(v -> scanQr());
        FrameLayout.LayoutParams scanParams = new FrameLayout.LayoutParams(
                dp(72), dp(42), Gravity.TOP | Gravity.END);
        scanParams.setMargins(0, dp(8), dp(10), 0);
        root.addView(scanButton, scanParams);
        setContentView(root);
        updateWelcomeVisibility();
    }

    private TextView makeButton(String text) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(ACCENT);
        shape.setCornerRadius(dp(12));
        button.setBackground(shape);
        return button;
    }

    private void updateWelcomeVisibility() {
        View welcome = root.findViewWithTag("welcome");
        if (welcome != null) welcome.setVisibility(webView.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
        scanButton.setVisibility(webView.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void scanQr() {
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST);
            return;
        }
        launchQrScanner();
    }

    private void launchQrScanner() {
        try {
            IntentIntegrator integrator = new IntentIntegrator(this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.setPrompt("Quét mã QR trên màn hình Karaoke TV");
            integrator.setBeepEnabled(false);
            integrator.setOrientationLocked(false);
            integrator.setBarcodeImageEnabled(false);
            integrator.initiateScan();
        } catch (Exception e) {
            Toast.makeText(this, "Không thể mở camera. Vui lòng kiểm tra quyền camera và thử lại.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchQrScanner();
            } else {
                Toast.makeText(this, "Bạn cần cấp quyền Camera để quét mã QR.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() == null) {
                Toast.makeText(this, "Bạn chưa quét mã QR.", Toast.LENGTH_SHORT).show();
            } else {
                String scanned = result.getContents().trim();
                if (isValidTvUrl(scanned)) {
                    tvUrl = scanned;
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(LAST_URL, tvUrl).apply();
                    openTv(tvUrl);
                } else {
                    Toast.makeText(this, "Mã QR không đúng định dạng kết nối Karaoke TV.", Toast.LENGTH_LONG).show();
                }
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private boolean isValidTvUrl(String value) {
        try {
            Uri uri = Uri.parse(value);
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null
                    && !uri.getQueryParameter("token").isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    private void openTv(String url) {
        webView.setVisibility(View.VISIBLE);
        updateWelcomeVisibility();
        webView.loadUrl(url);
    }

    private boolean handleNavigation(Uri uri) {
        if (uri == null) return true;
        Uri base = Uri.parse(tvUrl);
        String host = uri.getHost() == null ? "" : uri.getHost();
        if (host.equalsIgnoreCase(base.getHost()) && uri.getPort() == base.getPort()) {
            return false;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Không tìm thấy ứng dụng mở liên kết.", Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else if (webView != null && webView.getVisibility() == View.VISIBLE) {
            webView.setVisibility(View.GONE);
            updateWelcomeVisibility();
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
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        super.onDestroy();
    }
}
