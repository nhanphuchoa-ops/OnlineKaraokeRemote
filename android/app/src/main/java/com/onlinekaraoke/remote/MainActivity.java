package com.onlinekaraoke.remote;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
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
import android.text.InputFilter;
import android.text.InputType;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(14,14,17);
    private static final int ACCENT = Color.rgb(255,122,69);
    private static final String IP_PREFIX = "192.168.1.";
    private static final int TV_PORT = 8686;
    private static final String TV_TOKEN = "08d2209b-386a-4c9c-8ca9-98f3685e0bd1";
    private WebView webView;
    private EditText ipInput;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(Color.BLACK);
        }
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

        TextView info = text("Nhập 3 số cuối địa chỉ IP của TV.", 16, Color.LTGRAY, false);
        info.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(-1, -2);
        infoParams.topMargin = dp(22); panel.addView(info, infoParams);

        LinearLayout addressRow = new LinearLayout(this);
        addressRow.setOrientation(LinearLayout.HORIZONTAL);
        addressRow.setGravity(Gravity.CENTER);
        addressRow.setBackground(rounded(Color.rgb(38,40,47), 12));
        addressRow.setPadding(dp(12), dp(8), dp(12), dp(8));

        TextView prefix = text(IP_PREFIX, 20, Color.WHITE, true);
        addressRow.addView(prefix, new LinearLayout.LayoutParams(-2, dp(52)));

        ipInput = new EditText(this);
        ipInput.setSingleLine(true);
        ipInput.setText("132");
        ipInput.setSelectAllOnFocus(true);
        ipInput.setTextColor(Color.WHITE);
        ipInput.setHintTextColor(Color.GRAY);
        ipInput.setTextSize(20);
        ipInput.setGravity(Gravity.CENTER);
        ipInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        ipInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        ipInput.setBackgroundColor(Color.TRANSPARENT);
        addressRow.addView(ipInput, new LinearLayout.LayoutParams(dp(64), dp(52)));

        LinearLayout.LayoutParams ipParams = new LinearLayout.LayoutParams(-1, dp(68));
        ipParams.topMargin = dp(28); panel.addView(addressRow, ipParams);

        Button manual = button("KẾT NỐI");
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(54));
        mp.topMargin = dp(16); panel.addView(manual, mp);
        manual.setOnClickListener(v -> connectUsingIp());

        status = text("TV: 192.168.1.132\nCổng kết nối: 8686", 13, Color.LTGRAY, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(-1, -2);
        st.topMargin = dp(18); panel.addView(status, st);

        setContentView(panel);
    }

    private void connectUsingIp() {
        String last = ipInput.getText().toString().trim();
        if (last.isEmpty()) {
            status.setText("Vui lòng nhập 3 số cuối của IP TV.");
            return;
        }
        int n;
        try { n = Integer.parseInt(last); } catch (Exception e) { n = -1; }
        if (n < 1 || n > 254) {
            status.setText("Số IP phải nằm trong khoảng 1 đến 254.");
            return;
        }
        String address = "http://" + IP_PREFIX + n + ":" + TV_PORT + "/?token=" + TV_TOKEN;
        status.setText("Đang kết nối đến " + IP_PREFIX + n + "...");
        connect(address);
    }

    private void connect(String url) {
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        if (Build.VERSION.SDK_INT >= 21) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        }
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
