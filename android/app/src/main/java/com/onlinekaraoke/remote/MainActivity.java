package com.onlinekaraoke.remote;

import android.app.Activity;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.net.DhcpInfo;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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
import android.widget.Toast;
import java.net.InetAddress;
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
    private FrameLayout root;
    private WebView webView;
    private EditText ipInput;
    private TextView status;
    private Button searchButton;
    private String connectedUrl = "";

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
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(26), dp(24), dp(26), dp(24));

        TextView title = text("ONLINE KARAOKE", 26, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView info = text("Tìm TV tự động trong cùng mạng Wi-Fi\nhoặc nhập địa chỉ IP của TV.", 16, Color.LTGRAY, false);
        info.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = dp(18); panel.addView(info, ip);

        ipInput = new EditText(this);
        ipInput.setSingleLine(true);
        ipInput.setTextColor(Color.WHITE);
        ipInput.setHintTextColor(Color.GRAY);
        ipInput.setHint("Ví dụ: 192.168.1.37");
        ipInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        ipInput.setPadding(dp(14), 0, dp(14), 0);
        ipInput.setBackground(rounded(Color.rgb(38,40,47), 12));
        LinearLayout.LayoutParams field = new LinearLayout.LayoutParams(-1, dp(52));
        field.topMargin = dp(26); panel.addView(ipInput, field);

        Button manual = button("KẾT NỐI BẰNG IP");
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(52));
        mp.topMargin = dp(12); panel.addView(manual, mp);
        manual.setOnClickListener(v -> connectManual());

        searchButton = button("TÌM TV TRONG MẠNG WI-FI");
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(52));
        sp.topMargin = dp(12); panel.addView(searchButton, sp);
        searchButton.setOnClickListener(v -> searchNetwork());

        status = text("Điện thoại và TV cần kết nối cùng Wi-Fi.", 13, Color.LTGRAY, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(-1, -2);
        st.topMargin = dp(18); panel.addView(status, st);

        root.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private void connectManual() {
        String ip = ipInput.getText().toString().trim();
        if (ip.startsWith("http://") || ip.startsWith("https://")) {
            connect(ip); return;
        }
        if (!ip.matches("\\d{1,3}(\\.\\d{1,3}){3}")) {
            status.setText("Vui lòng nhập IP hợp lệ, ví dụ 192.168.1.37");
            return;
        }
        String[] parts = ip.split("\\.");
        for (String p : parts) if (Integer.parseInt(p) > 255) {
            status.setText("Địa chỉ IP không hợp lệ."); return;
        }
        connect("http://" + ip + ":" + TV_PORT + "/");
    }

    private void searchNetwork() {
        searchButton.setEnabled(false);
        status.setText("Đang tìm TV trong mạng Wi-Fi...");
        new Thread(() -> {
            try {
                WifiManager wifi = (WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                DhcpInfo dhcp = wifi == null ? null : wifi.getDhcpInfo();
                if (dhcp == null || dhcp.ipAddress == 0 || dhcp.netmask == 0)
                    throw new Exception("Không đọc được thông tin Wi-Fi. Hãy nhập IP TV thủ công.");
                long ip = Integer.toUnsignedLong(Integer.reverseBytes(dhcp.ipAddress));
                long mask = Integer.toUnsignedLong(Integer.reverseBytes(dhcp.netmask));
                long network = ip & mask;
                long broadcast = network | (~mask & 0xffffffffL);
                long hostCount = broadcast - network - 1;
                if (hostCount < 1 || hostCount > 1022) throw new Exception("Mạng Wi-Fi không hỗ trợ dò tự động. Hãy nhập IP TV.");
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
                        ipInput.setText(result);
                        status.setText("Đã tìm thấy thiết bị tại " + result + ". Đang kết nối...");
                        connect("http://" + result + ":" + TV_PORT + "/");
                    } else status.setText("Không tìm thấy TV ở cổng " + TV_PORT + ". Kiểm tra TV và Wi-Fi.");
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
        connectedUrl = url;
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
