package id.ypa.app;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.webkit.*;
import android.widget.*;
import java.io.ByteArrayInputStream;
import java.util.*;

public class MainActivity extends Activity {
    private static final String[] IKLAN = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "google-analytics.com", "adnxs.com", "taboola.com", "outbrain.com", "criteo.com",
        "popads.net", "popcash.net", "propellerads.com", "adsterra.com", "exoclick.com",
        "amazon-adsystem.com", "scorecardresearch.com", "pubmatic.com", "rubiconproject.com"
    };
    private static final String BERANDA = "<meta name=viewport content='width=device-width'>"
        + "<body style='font:22px sans-serif;text-align:center;line-height:2.4'>"
        + "<a href='https://studio.youtube.com'>YouTube</a><br>"
        + "<a href='https://www.instagram.com'>Instagram</a><br>"
        + "<a href='https://www.tiktok.com'>TikTok</a><br>"
        + "<a href='https://m.facebook.com'>Facebook</a><br>"
        + "<a href='https://chatgpt.com'>ChatGPT</a><br>"
        + "<a href='https://claude.ai'>Claude</a></body>";

    private final ArrayList<WebView> tab = new ArrayList<>();
    private WebView web;
    private FrameLayout isi;
    private EditText alamat;
    private volatile boolean blokir = true;
    private ValueCallback<Uri[]> pilihan;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(this);

        alamat = new EditText(this);
        alamat.setSingleLine();
        alamat.setHint("Alamat atau cari");
        alamat.setImeOptions(EditorInfo.IME_ACTION_GO);
        alamat.setOnEditorActionListener((v, a, e) -> {
            String t = v.getText().toString().trim();
            if (!t.isEmpty()) {
                if (t.startsWith("http")) web.loadUrl(t);
                else if (t.contains(".") && !t.contains(" ")) web.loadUrl("https://" + t);
                else web.loadUrl("https://www.google.com/search?q=" + Uri.encode(t));
            }
            return true;
        });
        bar.addView(alamat, new LinearLayout.LayoutParams(0, -2, 1));

        tombol(bar, "+").setOnClickListener(v -> tabBaru());
        tombol(bar, "Tab").setOnClickListener(v -> daftarTab());
        Button ad = tombol(bar, "AdBlock ON");
        ad.setOnClickListener(v -> {
            blokir = !blokir;
            ad.setText(blokir ? "AdBlock ON" : "AdBlock OFF");
            web.reload();
        });
        tombol(bar, "Salin").setOnClickListener(v -> {
            String u = web.getUrl();
            if (u == null || !u.startsWith("http")) return;
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                .setPrimaryClip(ClipData.newPlainText("link", u));
            Toast.makeText(this, "Link disalin", Toast.LENGTH_SHORT).show();
        });

        root.addView(bar);
        isi = new FrameLayout(this);
        root.addView(isi, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        tabBaru();
    }

    private Button tombol(LinearLayout bar, String teks) {
        Button t = new Button(this);
        t.setText(teks);
        t.setAllCaps(false);
        t.setMinWidth(0);
        t.setMinimumWidth(0);
        bar.addView(t, new LinearLayout.LayoutParams(-2, -2));
        return t;
    }

    private void tabBaru() {
        if (tab.size() >= 4) {
            Toast.makeText(this, "Maksimal 4 tab agar hemat RAM", Toast.LENGTH_SHORT).show();
            return;
        }
        WebView w = new WebView(this);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setBuiltInZoomControls(true);
        w.getSettings().setDisplayZoomControls(false);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String s = r.getUrl().getScheme();
                return !"https".equals(s) && !"http".equals(s);
            }
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String h = r.getUrl().getHost();
                if (blokir && !r.isForMainFrame() && h != null) {
                    for (String d : IKLAN) {
                        if (h.equals(d) || h.endsWith("." + d))
                            return new WebResourceResponse("text/plain", "utf-8",
                                new ByteArrayInputStream(new byte[0]));
                    }
                }
                return null;
            }
            @Override
            public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
                if (v == web) tulisAlamat(url);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pilihan != null) pilihan.onReceiveValue(null);
                pilihan = cb;
                try {
                    startActivityForResult(p.createIntent(), 1);
                } catch (ActivityNotFoundException e) {
                    pilihan = null;
                    return false;
                }
                return true;
            }
        });
        tab.add(w);
        tampil(w);
        w.loadDataWithBaseURL(null, BERANDA, "text/html", "utf-8", null);
    }

    private void tulisAlamat(String url) {
        alamat.setText(url != null && url.startsWith("http") ? url : "");
    }

    private void tampil(WebView w) {
        if (web != null) web.onPause();
        web = w;
        web.onResume();
        isi.removeAllViews();
        isi.addView(web);
        tulisAlamat(web.getUrl());
    }

    private void daftarTab() {
        String[] nama = new String[tab.size()];
        for (int i = 0; i < nama.length; i++) {
            String j = tab.get(i).getTitle();
            nama[i] = (i + 1) + ". " + (j == null || j.isEmpty() || j.startsWith("about:") ? "Beranda" : j);
        }
        new AlertDialog.Builder(this)
            .setItems(nama, (d, i) -> tampil(tab.get(i)))
            .setNegativeButton("Tutup tab ini", (d, i) -> {
                WebView lama = web;
                tab.remove(lama);
                isi.removeAllViews();
                lama.destroy();
                web = null;
                if (tab.isEmpty()) tabBaru(); else tampil(tab.get(tab.size() - 1));
            })
            .show();
    }

    @Override
    protected void onActivityResult(int kode, int hasil, Intent data) {
        if (kode != 1 || pilihan == null) return;
        pilihan.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(hasil, data));
        pilihan = null;
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
