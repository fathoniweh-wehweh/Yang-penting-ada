package id.ypa.app;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    // kategori, nama, alamat, warna, mode: hp / desktop / chrome
    private static final String[][] SITUS = {
        {"Media sosial", "YouTube", "https://m.youtube.com", "#E53935", "hp"},
        {"Media sosial", "Instagram", "https://www.instagram.com", "#C13584", "hp"},
        {"Media sosial", "TikTok", "https://www.tiktok.com/foryou", "#222222", "desktop"},
        {"Media sosial", "Facebook", "https://m.facebook.com", "#1877F2", "hp"},
        {"Media sosial", "X", "https://x.com", "#222222", "hp"},
        {"Kreator", "YT Studio", "https://studio.youtube.com", "#B71C1C", "chrome"},
        {"Kreator", "TikTok Studio", "https://www.tiktok.com/tiktokstudio/upload", "#00897B", "desktop"},
        {"AI", "ChatGPT", "https://chatgpt.com", "#10A37F", "hp"},
        {"AI", "Claude", "https://claude.ai", "#C15F3C", "hp"},
        {"AI", "Gemini", "https://gemini.google.com", "#4285F4", "chrome"},
        {"AI", "Meta AI", "https://www.meta.ai", "#0668E1", "hp"},
        {"Email & file", "Gmail", "https://mail.google.com", "#D93025", "chrome"},
        {"Email & file", "Drive", "https://drive.google.com", "#188038", "chrome"},
        {"Email & file", "Foto", "https://photos.google.com", "#F29900", "chrome"},
        {"Email & file", "Outlook", "https://outlook.live.com", "#0F6CBD", "hp"},
    };

    // hanya satu halaman web yang hidup, supaya HP tidak cepat panas
    private final Map<String, WebView> tab = new HashMap<>();
    private WebView web;
    private FrameLayout isi, layarPenuh;
    private View beranda;
    private TextView judul;
    private ProgressBar muat;
    private ValueCallback<Uri[]> pilihan;
    private WebChromeClient.CustomViewCallback tutupVideo;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = kolom();
        root.setBackgroundColor(Color.parseColor("#121212"));

        judul = teks("Upload Hub", 20);
        judul.setPadding(dp(16), dp(12), dp(16), dp(12));
        root.addView(judul);

        muat = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        muat.setVisibility(View.INVISIBLE);
        root.addView(muat, new LinearLayout.LayoutParams(-1, dp(4)));

        isi = new FrameLayout(this);
        root.addView(isi, new LinearLayout.LayoutParams(-1, 0, 1));
        beranda = buatBeranda();
        isi.addView(beranda);

        LinearLayout bawah = new LinearLayout(this);
        tombolBawah(bawah, "⌂\nBeranda", v -> keBeranda());
        tombolBawah(bawah, "←\nKembali", v -> onBackPressed());
        tombolBawah(bawah, "↻\nMuat ulang", v -> { if (web != null) web.reload(); });
        tombolBawah(bawah, "🔑\nKata sandi", v -> menuSandi());
        root.addView(bawah);

        layarPenuh = new FrameLayout(this);
        layarPenuh.setBackgroundColor(Color.BLACK);
        layarPenuh.setVisibility(View.GONE);
        FrameLayout dasar = new FrameLayout(this);
        dasar.addView(root);
        dasar.addView(layarPenuh);
        setContentView(dasar);
    }

    private View buatBeranda() {
        LinearLayout daftar = kolom();
        daftar.setPadding(dp(12), 0, dp(12), dp(12));
        int kolomMax = getResources().getConfiguration().smallestScreenWidthDp >= 600 ? 5 : 3;
        String kategori = "";
        GridLayout grid = null;
        for (String[] s : SITUS) {
            if (!s[0].equals(kategori)) {
                kategori = s[0];
                TextView k = teks(kategori, 15);
                k.setPadding(dp(4), dp(16), 0, dp(8));
                daftar.addView(k);
                grid = new GridLayout(this);
                grid.setColumnCount(kolomMax);
                daftar.addView(grid, new LinearLayout.LayoutParams(-1, -2));
            }
            TextView kartu = teks(s[1], 15);
            kartu.setGravity(Gravity.CENTER);
            GradientDrawable latar = new GradientDrawable();
            latar.setColor(Color.parseColor(s[3]));
            latar.setCornerRadius(dp(16));
            kartu.setBackground(latar);
            kartu.setOnClickListener(v -> buka(s));
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            p.width = 0;
            p.height = dp(72);
            p.setMargins(dp(4), dp(4), dp(4), dp(4));
            grid.addView(kartu, p);
        }
        ScrollView geser = new ScrollView(this);
        geser.addView(daftar);
        return geser;
    }

    private void buka(String[] s) {
        if (s[4].equals("chrome")) { diChrome(s[2]); return; }
        WebView w = tab.get(s[1]);
        if (w == null) {
            tutupWeb();
            w = buatWeb(s[4].equals("desktop"));
            tab.put(s[1], w);
            isi.addView(w);
            w.loadUrl(s[2]);
        }
        tampilkan(w, s[1]);
    }

    private void tampilkan(View v, String nama) {
        for (int i = 0; i < isi.getChildCount(); i++) isi.getChildAt(i).setVisibility(View.GONE);
        v.setVisibility(View.VISIBLE);
        web = v instanceof WebView ? (WebView) v : null;
        judul.setText(nama);
        muat.setVisibility(View.INVISIBLE);
    }

    private void keBeranda() {
        tutupWeb();
        tampilkan(beranda, "Upload Hub");
    }

    // tutup halaman lama: video berhenti, memori lega, login tetap tersimpan
    private void tutupWeb() {
        if (tutupVideo != null) tutupVideo.onCustomViewHidden();
        layarPenuh.removeAllViews();
        layarPenuh.setVisibility(View.GONE);
        tutupVideo = null;
        for (WebView w : tab.values()) {
            isi.removeView(w);
            w.clearCache(true);
            w.destroy();
        }
        tab.clear();
        web = null;
    }

    // Custom Tab: Chrome tampil di dalam aplikasi, login Google diterima
    private void diChrome(String alamat) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(alamat));
        Bundle x = new Bundle();
        x.putBinder("android.support.customtabs.extra.SESSION", null);
        i.putExtras(x);
        mulai(i);
    }

    private void mulai(Intent i) {
        try { startActivity(i); }
        catch (ActivityNotFoundException e) { pesan("Aplikasi untuk membuka ini tidak ditemukan"); }
    }

    private WebView buatWeb(boolean desktop) {
        WebView w = new WebView(this);
        WebSettings a = w.getSettings();
        a.setJavaScriptEnabled(true);
        a.setDomStorageEnabled(true);
        a.setBuiltInZoomControls(true);
        a.setDisplayZoomControls(false);
        a.setUseWideViewPort(true);
        if (desktop) {
            a.setLoadWithOverviewMode(true);
            a.setUserAgentString(a.getUserAgentString()
                .replaceFirst("\\(.*?\\)", "(X11; Linux x86_64)")
                .replace("Mobile ", "").replace("Version/4.0 ", ""));
        }
        w.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_YES);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, true);

        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String skema = u.getScheme();
                if ("mailto".equals(skema) || "tel".equals(skema)) {
                    mulai(new Intent(Intent.ACTION_VIEW, u));
                    return true;
                }
                if ("accounts.google.com".equals(u.getHost())) {
                    tawarkanChrome(v.getUrl());
                    return true;
                }
                return !"https".equals(skema) && !"http".equals(skema);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                if (v != web) return;
                muat.setProgress(p);
                muat.setVisibility(p < 100 ? View.VISIBLE : View.INVISIBLE);
            }
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pilihan != null) pilihan.onReceiveValue(null);
                pilihan = cb;
                Intent i = p.createIntent();
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                try { startActivityForResult(i, 1); }
                catch (ActivityNotFoundException e) { pilihan = null; return false; }
                return true;
            }
            @Override
            public void onShowCustomView(View v, CustomViewCallback cb) {
                tutupVideo = cb;
                layarPenuh.addView(v);
                layarPenuh.setVisibility(View.VISIBLE);
            }
            @Override
            public void onHideCustomView() {
                layarPenuh.removeAllViews();
                layarPenuh.setVisibility(View.GONE);
                tutupVideo = null;
            }
        });
        w.setDownloadListener((alamat, ua, cd, mime, n) -> unduh(alamat, ua, cd, mime));
        return w;
    }

    private void unduh(String alamat, String ua, String cd, String mime) {
        if (!alamat.startsWith("http")) { pesan("File ini belum bisa diunduh dari aplikasi"); return; }
        try {
            String nama = URLUtil.guessFileName(alamat, cd, mime);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(alamat));
            String kuki = CookieManager.getInstance().getCookie(alamat);
            if (kuki != null) r.addRequestHeader("Cookie", kuki);
            r.addRequestHeader("User-Agent", ua);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            if (Build.VERSION.SDK_INT >= 29)
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, nama);
            else
                r.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, nama);
            getSystemService(DownloadManager.class).enqueue(r);
            pesan("Mengunduh " + nama);
        } catch (Exception e) { pesan("Unduhan gagal"); }
    }

    private void tawarkanChrome(String asal) {
        new AlertDialog.Builder(this)
            .setTitle("Login Google")
            .setMessage("Google menolak login di dalam aplikasi. Buka situs ini lewat Chrome, atau pilih login dengan email.")
            .setPositiveButton("Buka di Chrome", (d, x) -> diChrome(asal))
            .setNegativeButton("Batal", null)
            .show();
    }

    // Kata sandi disimpan oleh pengelola sandi Android, bukan oleh aplikasi ini
    private void menuSandi() {
        String[] menu = {"Aktifkan isi otomatis", "Lihat sandi tersimpan di Google"};
        new AlertDialog.Builder(this).setTitle("Kata sandi").setItems(menu, (d, n) -> {
            if (n == 1) { diChrome("https://passwords.google.com"); return; }
            android.view.autofill.AutofillManager am = getSystemService(android.view.autofill.AutofillManager.class);
            if (am != null && am.hasEnabledAutofillServices()) pesan("Isi otomatis untuk aplikasi ini sudah aktif");
            else mulai(new Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE, Uri.parse("package:" + getPackageName())));
        }).show();
    }

    private LinearLayout kolom() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView teks(String t, int ukuran) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(ukuran);
        v.setTextColor(Color.WHITE);
        return v;
    }

    private void tombolBawah(LinearLayout baris, String t, View.OnClickListener aksi) {
        TextView v = teks(t, 12);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(8), 0, dp(8));
        v.setOnClickListener(aksi);
        baris.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private void pesan(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (web != null) web.onPause();
        CookieManager.getInstance().flush();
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
        if (tutupVideo != null) tutupVideo.onCustomViewHidden();
        else if (web != null && web.canGoBack()) web.goBack();
        else if (web != null) keBeranda();
        else super.onBackPressed();
    }
}
