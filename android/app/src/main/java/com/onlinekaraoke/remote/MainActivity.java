package com.onlinekaraoke.remote;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.graphics.Color;

public class MainActivity extends Activity {
    private static final String APP_URL = "https://nhanphuchoa-ops.github.io/OnlineKaraokeRemote/tablet/index.html";
    private WebView webView;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(1024, 1024);
        showLoading();
        openApp();
    }

    private void showLoading() {
        TextView loading = new TextView(this);
        loading.setText("VXM KARAOKE\nĐang kết nối...");
        loading.setTextColor(Color.WHITE);
        loading.setTextSize(22);
        loading.setGravity(17);
        loading.setBackgroundColor(Color.rgb(14, 14, 17));
        setContentView(loading);
    }

    private void openApp() {
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(14, 14, 17));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                setContentView(webView);
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                TextView error = new TextView(MainActivity.this);
                error.setText("Không thể tải VXM Karaoke.\nHãy kiểm tra kết nối Internet rồi mở lại ứng dụng.\n\n" + description);
                error.setTextColor(Color.WHITE);
                error.setTextSize(18);
                error.setGravity(17);
                error.setBackgroundColor(Color.rgb(14, 14, 17));
                setContentView(error);
            }
        });
        webView.loadUrl(APP_URL);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
