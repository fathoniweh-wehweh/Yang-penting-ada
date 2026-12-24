package id.ypa.app;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import android.widget.*;

public class MainActivity extends Activity {
    // nama, alamat, mode: hp / desktop / chrome
    private static final String[][] SITUS = {
        {"YouTube", "https://studio.youtube.com", "chrome"},
        {"Instagram", "https://www.instagram.com", "hp"},
        {"TikTok", "https://www.tiktok.com/tiktokstudio/upload", "desktop"},
        {"Facebook", "https://m.facebook.com", "hp"},
        {"X", "https://x.com", "hp"},
        {"ChatGPT", "https://chatgpt.com", "hp"},
        {"Claude", "https://claude.ai", "hp"},
        {"Gemini", "https://gemini.google.com", "chrome"},
        {"Meta AI", "https://www.meta.ai", "hp"},
    };
    private WebView web;
    private ValueCallback<Uri[]> pilihan;
    private String uaHp;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout menu = new LinearLayout(this);
        for (String[] s : SITUS) {
            Button t = new Button(this);
            t.setText(s[0]);
            t.setAllCaps(false);
            t.setOnClickListener(v -> buka(s));
            menu.addView(t);
        }
        HorizontalScrollView geser = new HorizontalScrollView(this);
        geser.addView(menu);
        root.addView(geser);

        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        WebSettings w = web.getSettings();
        w.setJavaScriptEnabled(true);
        w.setDomStorageEnabled(true);
        w.setBuiltInZoomControls(true);
        w.setDisplayZoomControls(false);
        uaHp = w.getUserAgentString();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                // abaikan tautan yang memaksa buka aplikasi asli
                String skema = r.getUrl().getScheme();
                return !"https".equals(skema) && !"http".equals(skema);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pilihan != null) pilihan.onReceiveValue(null);
                pilihan = cb;
                Intent i = p.createIntent();
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                try {
                    startActivityForResult(i, 1);
                } catch (ActivityNotFoundException e) {
                    pilihan = null;
                    return false;
                }
                return true;
            }
        });
        buka(SITUS[1]);
    }

    private void buka(String[] s) {
        if (s[2].equals("chrome")) {
            // login Google ditolak di WebView, jadi dibuka di browser
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(s[1])));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Browser tidak ditemukan", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        boolean desktop = s[2].equals("desktop");
        WebSettings w = web.getSettings();
        w.setUserAgentString(desktop
            ? uaHp.replaceFirst("\\(.*?\\)", "(X11; Linux x86_64)").replace("Mobile ", "").replace("Version/4.0 ", "")
            : uaHp);
        w.setUseWideViewPort(true);
        w.setLoadWithOverviewMode(desktop);
        web.loadUrl(s[1]);
    }

    @Override
    protected void onActivityResult(int kode, int hasil, Intent data) {
        if (kode != 1 || pilihan == null) return;
        Uri[] uri = WebChromeClient.FileChooserParams.parseResult(hasil, data);
        if (hasil == RESULT_OK && data != null && data.getClipData() != null) {
            ClipData c = data.getClipData();
            uri = new Uri[c.getItemCount()];
            for (int i = 0; i < uri.length; i++) uri[i] = c.getItemAt(i).getUri();
        }
        pilihan.onReceiveValue(uri);
        pilihan = null;
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
