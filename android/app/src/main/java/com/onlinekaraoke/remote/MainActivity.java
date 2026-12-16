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
    private static final String IP_PREFIX = "192.168.1.";
    // Token copied from the TV QR URL supplied by the user.
    private static final String TV_TOKEN = "31083ade-b963-4167-87f5-676455c6a4fe";
    private WebView webView;
    private EditText lastOctetInput;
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

        TextView info = text("Giữ nguyên mã xác thực TV.\nBạn chỉ cần nhập 3 số cuối của địa chỉ IP.", 16, Color.LTGRAY, false);
        info.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(-1, -2);
        infoParams.topMargin = dp(18); panel.addView(info, infoParams);

        LinearLayout ipRow = new LinearLayout(this);
        ipRow.setOrientation(LinearLayout.HORIZONTAL);
        ipRow.setGravity(Gravity.CENTER);
        ipRow.setPadding(dp(12), dp(8), dp(12), dp(8));
        ipRow.setBackground(rounded(Color.rgb(38,40,47), 12));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(68));
        rowParams.topMargin = dp(26);
        panel.addView(ipRow, rowParams);

        TextView prefix = text(IP_PREFIX, 21, Color.WHITE, true);
        ipRow.addView(prefix, new LinearLayout.LayoutParams(-2, -2));

        lastOctetInput = new EditText(this);
        lastOctetInput.setSingleLine(true);
        lastOctetInput.setText("37");
        lastOctetInput.setSelectAllOnFocus(true);
        lastOctetInput.setTextColor(Color.WHITE);
        lastOctetInput.setHintTextColor(Color.GRAY);
        lastOctetInput.setTextSize(22);
        lastOctetInput.setGravity(Gravity.CENTER);
        lastOctetInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        lastOctetInput.setPadding(dp(4), 0, dp(4), 0);
        lastOctetInput.setBackgroundColor(Color.TRANSPARENT);
        ipRow.addView(lastOctetInput, new LinearLayout.LayoutParams(dp(58), -1));

        Button manual = button("KẾT NỐI");
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(52));
        mp.topMargin = dp(14); panel.addView(manual, mp);
        manual.setOnClickListener(v -> connectUsingLastOctet());

        searchButton = button("TÌM TV TRONG MẠNG WI-FI");
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(52));
        sp.topMargin = dp(12); panel.addView(searchButton, sp);
        searchButton.setOnClickListener(v -> searchNetwork());

        status = text("Ví dụ: nhập 55 để kết nối 192.168.1.55\nCổng 8686 và token QR được giữ nguyên.", 13, Color.LTGRAY, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(-1, -2);
        st.topMargin = dp(18); panel.addView(status, st);

        setContentView(panel);
    }

    private void connectUsingLastOctet() {
        String value = lastOctetInput.getText().toString().trim();
        try {
            int last = Integer.parseInt(value);
            if (last < 1 || last > 254) throw new NumberFormatException();
            String address = "http://" + IP_PREFIX + last + ":" + TV_PORT + "/?token=" + TV_TOKEN;
            connect(address);
        } catch (Exception e) {
            status.setText("Vui lòng nhập số cuối IP từ 1 đến 254, ví dụ 37, 55 hoặc 66.");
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
                    throw new Exception("Không đọc được thông tin Wi-Fi.");
                long ip = Integer.toUnsignedLong(Integer.reverseBytes(dhcp.ipAddress));
                long mask = Integer.toUnsignedLong(Integer.reverseBytes(dhcp.netmask));
                long network = ip & mask;
                long broadcast = network | (~mask & 0xffffffffL);
                long hostCount = broadcast - network - 1;
                if (hostCount < 1 || hostCount > 1022)
                    throw new Exception("Mạng Wi-Fi không hỗ trợ dò tự động.");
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
                    if (result != null && result.startsWith(IP_PREFIX)) {
                        lastOctetInput.setText(result.substring(IP_PREFIX.length()));
                        status.setText("Đã tìm thấy TV tại " + result + ". Nhấn KẾT NỐI.");
                    } else if (result != null) {
                        status.setText("Tìm thấy thiết bị " + result + " nhưng không thuộc dải 192.168.1.x. Hãy nhập IP phù hợp.");
                    } else status.setText("Không tìm thấy TV. Hãy kiểm tra cùng Wi-Fi hoặc nhập số cuối IP.");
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
