package com.onlinekaraoke.remote;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.net.Uri;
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
    private static final String IP_PREFIX = "192.168.1.";
    private static final int TV_PORT = 8686;
    private String tvToken = "31083ade-b963-4167-87f5-676455c6a4fe";
    private WebView webView;
    private EditText lastOctetInput;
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

        TextView info = text("Quét mã QR trên TV bằng điện thoại, sau đó sao chép toàn bộ địa chỉ liên kết.", 16, Color.LTGRAY, false);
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

        Button pasteButton = button("QUÉT MÃ QR RỒI COPY VÀO ĐÂY");
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(58));
        pp.topMargin = dp(12); panel.addView(pasteButton, pp);
        pasteButton.setOnClickListener(v -> pasteQrAddress());

        status = text("Sau khi quét QR, chọn Sao chép liên kết rồi nhấn nút màu cam bên dưới. Ứng dụng sẽ tự lấy IP và mã xác thực.", 13, Color.LTGRAY, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(-1, -2);
        st.topMargin = dp(18); panel.addView(status, st);

        setContentView(panel);
    }

    private void pasteQrAddress() {
        try {
            ClipboardManager clipboard = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null || !clipboard.hasPrimaryClip()) {
                status.setText("Chưa có liên kết QR được sao chép. Hãy quét mã QR trên TV và chọn Sao chép liên kết trước.");
                return;
            }
            ClipData clip = clipboard.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) throw new Exception("Không đọc được nội dung đã sao chép.");
            CharSequence copied = clip.getItemAt(0).coerceToText(this);
            String address = copied == null ? "" : copied.toString().trim();
            Uri uri = Uri.parse(address);
            String host = uri.getHost();
            String token = uri.getQueryParameter("token");
            if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    || host == null || token == null || token.trim().isEmpty()
                    || uri.getPort() != TV_PORT) {
                status.setText("Liên kết chưa đúng. Hãy sao chép toàn bộ URL trong mã QR của TV, gồm cả ?token=...");
                return;
            }
            tvToken = token;
            String[] parts = host.split("\\.");
            if (parts.length == 4 && host.startsWith("192.168.1.")) {
                lastOctetInput.setText(parts[3]);
                status.setText("Đã nhận địa chỉ TV " + host + " và mã xác thực. Nhấn KẾT NỐI để tiếp tục.");
            } else {
                status.setText("Đã nhận mã xác thực QR. IP TV không thuộc dải 192.168.1.x nên hãy nhập 3 số cuối phù hợp.");
            }
        } catch (Exception e) {
            status.setText("Không đọc được mã QR đã sao chép. Hãy thử sao chép lại toàn bộ liên kết.");
        }
    }

    private void connectUsingLastOctet() {
        String value = lastOctetInput.getText().toString().trim();
        try {
            int last = Integer.parseInt(value);
            if (last < 1 || last > 254) throw new NumberFormatException();
            String address = "http://" + IP_PREFIX + last + ":" + TV_PORT + "/?token=" + tvToken;
            connect(address);
        } catch (Exception e) {
            status.setText("Vui lòng nhập số cuối IP từ 1 đến 254, ví dụ 37, 55 hoặc 66.");
        }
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
