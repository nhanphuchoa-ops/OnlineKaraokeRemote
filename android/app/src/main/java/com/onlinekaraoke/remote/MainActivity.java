package com.onlinekaraoke.remote;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(14,14,17);
    private static final int ACCENT = Color.rgb(255,122,69);
    private static final int TV_PORT = 8686;
    private static final String TV_TOKEN = "b6c12e64-5d07-4e93-a161-2a297b8137f9";
    private WebView webView;
    private EditText ipInput;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.BLACK);
        showHome();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(15);
        b.setAllCaps(false); b.setBackground(rounded(ACCENT, 12));
        return b;
    }

    private void showHome() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(26), dp(24), dp(26), dp(24));
        panel.setBackgroundColor(BG);

        TextView title = text("ONLINE KARAOKE", 26, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView info = text("Nhập địa chỉ IP đầy đủ của TV.", 16, Color.LTGRAY, false);
        info.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(-1, -2);
        infoParams.topMargin = dp(22); panel.addView(info, infoParams);

        ipInput = new EditText(this);
        ipInput.setSingleLine(true);
        ipInput.setText("");
        ipInput.setHint("Ví dụ: 192.168.1.61");
        ipInput.setSelectAllOnFocus(true);
        ipInput.setTextColor(Color.WHITE);
        ipInput.setHintTextColor(Color.GRAY);
        ipInput.setTextSize(20);
        ipInput.setGravity(Gravity.CENTER);
        ipInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        ipInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        ipInput.setBackground(rounded(Color.rgb(38,40,47), 12));
        LinearLayout.LayoutParams ipParams = new LinearLayout.LayoutParams(-1, dp(68));
        ipParams.topMargin = dp(28); panel.addView(ipInput, ipParams);

        Button manual = button("KẾT NỐI");
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(54));
        mp.topMargin = dp(16); panel.addView(manual, mp);
        manual.setOnClickListener(v -> connectUsingIp());

        status = text("Ví dụ: 192.168.1.61\nCổng 8686 và mã xác thực TV hiện tại được giữ nguyên.", 13, Color.LTGRAY, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(-1, -2);
        st.topMargin = dp(18); panel.addView(status, st);

        setContentView(panel);
    }

    private boolean isValidIpv4(String ip) {
        String[] parts = ip.split("\\.", -1);
        if (parts.length != 4) return false;
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3) return false;
            for (int i = 0; i < part.length(); i++) {
                if (!Character.isDigit(part.charAt(i))) return false;
            }
            int n;
            try { n = Integer.parseInt(part); } catch (Exception e) { return false; }
            if (n < 0 || n > 255) return false;
        }
        return true;
    }

    private void connectUsingIp() {
        String ip = ipInput.getText().toString().trim();
        if (!isValidIpv4(ip)) {
            status.setText("Địa chỉ IP chưa đúng. Hãy nhập đủ 4 nhóm số, ví dụ 192.168.1.61.");
            return;
        }
        String address = "http://" + ip + ":" + TV_PORT + "/?token=" + TV_TOKEN;
        connect(address);
    }

    private void connect(String url) {
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl(url);
        setContentView(webView);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else if (webView != null) { webView.destroy(); webView = null; showHome(); }
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
