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
    private TextView message;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(1024, 1024);
        openApp();
    }

    private void openApp() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(14, 14, 17));

        message = new TextView(this);
        message.setText("VXM KARAOKE\nĐang kết nối Internet...");
        message.setTextColor(Color.WHITE);
        message.setTextSize(20);
        message.setGravity(17);
        message.setBackgroundColor(Color.rgb(14, 14, 17));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(14, 14, 17));
        // Software rendering is more reliable on some older Android 4.4 devices.
        webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);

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
                message.setVisibility(View.GONE);
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                message.setText("KHÔNG TẢI ĐƯỢC VXM KARAOKE\n\n" +
                    description + "\n\nKiểm tra Wi-Fi/Internet rồi thoát và mở lại ứng dụng.");
                message.setVisibility(View.VISIBLE);
            }
        });

        root.addView(webView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(message, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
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
