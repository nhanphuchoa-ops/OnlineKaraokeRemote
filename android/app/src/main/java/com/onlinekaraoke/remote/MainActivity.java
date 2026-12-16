package com.onlinekaraoke.remote;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.net.DhcpInfo;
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
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(14,14,17);
    private static final int ACCENT = Color.rgb(255,122,69);
    private static final int TV_PORT = 8686;
    private WebView webView;
    private EditText addressInput;
    private TextView status;
    private Button searchButton;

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

        TextView info = text("Nhập hoặc dán TOÀN BỘ địa chỉ kết nối\nđược mã QR cung cấp trên TV.", 16, Color.LTGRAY, false);
        info.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(-1, -2);
        infoParams.topMargin = dp(18); panel.addView(info, infoParams);

        addressInput = new EditText(this);
        addressInput.setSingleLine(true);
        addressInput.setTextColor(Color.WHITE);
        addressInput.setHintTextColor(Color.GRAY);
        addressInput.setTextSize(14);
        addressInput.setHint("http://192.168.1.37:8686/?token=...");
        addressInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        addressInput.setPadding(dp(14), 0, dp(14), 0);
        addressInput.setBackground(rounded(Color.rgb(38,40,47), 12));
        LinearLayout.LayoutParams field = new LinearLayout.LayoutParams(-1, dp(58));
        field.topMargin = dp(26); panel.addView(addressInput, field);

        Button manual = button("KẾT NỐI");
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(52));
        mp.topMargin = dp(12); panel.addView(manual, mp);
        manual.setOnClickListener(v -> connectManual());

        searchButton = button("TÌM TV TRONG MẠNG WI-FI");
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(52));
        sp.topMargin = dp(12); panel.addView(searchButton, sp);
        searchButton.setOnClickListener(v -> searchNetwork());

        status = text("Điện thoại và TV cần cùng Wi-Fi.\nTìm IP tự động không thay thế được token xác thực.", 13, Color.LTGRAY, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(-1, -2);
        st.topMargin = dp(18); panel.addView(status, st);

        setContentView(panel);
    }

    private void connectManual() {
        String address = addressInput.getText().toString().trim();
        try {
            Uri uri = Uri.parse(address);
            String scheme = uri.getScheme();
            String token = uri.getQueryParameter("token");
            if (!(("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null && token != null && !token.trim().isEmpty())) {
                status.setText("Địa chỉ chưa đầy đủ. Hãy dán nguyên đường dẫn từ mã QR trên TV, bao gồm ?token=...");
                return;
            }
            if (uri.getPort() != -1 && uri.getPort() != TV_PORT) {
                status.setText("Cổng kết nối không đúng. Vui lòng dùng địa chỉ QR trên TV.");
                return;
            }
            connect(address);
        } catch (Exception e) {
            status.setText("Địa chỉ không hợp lệ. Hãy dán nguyên đường dẫn từ mã QR trên TV.");
        }
    }

    private void searchNetwork() {
        searchButton.setEnabled(false);
        status.setText("Đang tìm thiết bị có cổng " + TV_PORT + " trong mạng Wi-Fi...");
        new Thread(() -> {
            try {
                WifiManager wifi = (WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                DhcpInfo dhcp = wifi == null ? null : wifi.getDhcpInfo();
                if (dhcp == null || dhcp.ipAddress == 0 || dhcp.netmask == 0)
                    throw new Exception("Không đọc được thông tin Wi-Fi. Hãy dán địa chỉ QR đầy đủ.");
                long ip = Integer.toUnsignedLong(Integer.reverseBytes(dhcp.ipAddress));
                long mask = Integer.toUnsignedLong(Integer.reverseBytes(dhcp.netmask));
                long network = ip & mask;
                long broadcast = network | (~mask & 0xffffffffL);
                long hostCount = broadcast - network - 1;
                if (hostCount < 1 || hostCount > 1022)
                    throw new Exception("Mạng Wi-Fi không hỗ trợ dò tự động. Hãy dán địa chỉ QR đầy đủ.");
                ExecutorService pool = Executors.newFixedThreadPool(32);
                List<Future<String>> tasks = new ArrayList<>();
                for (long n = network + 1; n < broadcast; n++) {
                    if (n == ip) continue;
                    final int candidate = (int)n;
                    tasks.add(pool.submit(() -> {
                        String host = intToIp(candidate);
                        try (Socket socket = new Socket()) {
                            socket.connect(new InetSocketAddress(host, TV_PORT), 450);
                            return host;
                        } catch (Exception ignored) { return null; }
                    }));
                }
                String found = null;
                long deadline = System.currentTimeMillis() + 12000;
                for (Future<String> f : tasks) {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0) break;
                    try {
                        String host = f.get(left, TimeUnit.MILLISECONDS);
                        if (host != null) { found = host; break; }
                    } catch (Exception ignored) { }
                }
                pool.shutdownNow();
                final String result = found;
                runOnUiThread(() -> {
                    searchButton.setEnabled(true);
                    if (result != null) {
                        addressInput.setText("http://" + result + ":" + TV_PORT + "/?token=");
                        status.setText("Đã tìm thấy TV tại " + result + ". Hãy bổ sung token từ địa chỉ QR rồi nhấn KẾT NỐI.");
                    } else status.setText("Không tìm thấy TV. Hãy kiểm tra cùng Wi-Fi hoặc dán địa chỉ QR đầy đủ.");
                });
            } catch (Exception e) {
                runOnUiThread(() -> { searchButton.setEnabled(true); status.setText(e.getMessage()); });
            }
        }).start();
    }

    private String intToIp(int value) {
        return ((value >> 24) & 0xff) + "." + ((value >> 16) & 0xff) + "." + ((value >> 8) & 0xff) + "." + (value & 0xff);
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
