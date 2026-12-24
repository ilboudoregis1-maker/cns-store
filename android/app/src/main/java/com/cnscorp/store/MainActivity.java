package com.cnscorp.store;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.util.HashMap;

public class MainActivity extends Activity {
  static final String SITE = "https://ilboudoregis1-maker.github.io/cns-store/";
  WebView w;
  DownloadManager dm;
  SharedPreferences paquets;
  final Handler h = new Handler(Looper.getMainLooper());
  final HashMap<String, String> occupe = new HashMap<>();

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
    paquets = getSharedPreferences("paquets", MODE_PRIVATE);
    w = new WebView(this);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setUserAgentString(s.getUserAgentString() + " CNSStore");
    w.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri x = r.getUrl();
        String u = x.toString();
        if ("cns".equals(x.getScheme())) { etat(x.getQueryParameter("u")); return true; }
        if (u.startsWith("https://") && (u.endsWith(".apk") || u.endsWith(".apk#maj"))) { toucher(u.replace("#maj", ""), u.endsWith("#maj")); return true; }
        if (u.startsWith(SITE)) return false;
        startActivity(new Intent(Intent.ACTION_VIEW, x));
        return true;
      }
      @Override
      public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
        if (r.isForMainFrame())
          v.loadData("<meta name=viewport content='width=device-width'><h3>Pas de connexion</h3><a href='" + SITE + "'>R%C3%A9essayer</a>", "text/html", "utf-8");
      }
    });
    setContentView(w);
    w.loadUrl(SITE);
  }

  Intent lancement(String url) {
    String p = paquets.getString(url, null);
    return p == null ? null : getPackageManager().getLaunchIntentForPackage(p);
  }

  void dire(String url, String v) {
    if ("ouvrir".equals(v) || "err".equals(v) || "installer".equals(v)) occupe.remove(url); else occupe.put(url, v);
    w.evaluateJavascript("window.progres&&progres(" + org.json.JSONObject.quote(url) + ",'" + v + "')", null);
  }

  void etat(String url) {
    String v = occupe.get(url);
    dire(url, v != null ? v : lancement(url) != null ? "ouvrir" : "installer");
  }

  void toucher(String url, boolean maj) {
    if (occupe.containsKey(url)) return;
    Intent i = lancement(url);
    if (i != null && !maj) { startActivity(i); return; }
    if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
      Toast.makeText(this, "Autorisez CNS Store puis revenez", Toast.LENGTH_LONG).show();
      startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
      return;
    }
    long id = dm.enqueue(new DownloadManager.Request(Uri.parse(url))
        .setTitle(Uri.parse(url).getLastPathSegment())
        .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, System.currentTimeMillis() + ".apk"));
    dire(url, "0");
    suivre(url, id);
  }

  void suivre(String url, long id) {
    try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(id))) {
      if (c == null || !c.moveToFirst()) { dire(url, "err"); return; }
      int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
      long fait = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
      long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
      if (st == DownloadManager.STATUS_FAILED) dire(url, "err");
      else if (st == DownloadManager.STATUS_SUCCESSFUL) { dire(url, "inst"); new Thread(() -> installer(url, id)).start(); }
      else { dire(url, String.valueOf(total > 0 ? fait * 100 / total : 0)); h.postDelayed(() -> suivre(url, id), 400); }
    }
  }

  void installer(String url, long id) {
    try {
      PackageInstaller pi = getPackageManager().getPackageInstaller();
      int sid = pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
      try (PackageInstaller.Session s = pi.openSession(sid)) {
        try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(dm.openDownloadedFile(id));
             OutputStream out = s.openWrite("app", 0, -1)) {
          byte[] t = new byte[65536];
          for (int n; (n = in.read(t)) > 0; ) out.write(t, 0, n);
          s.fsync(out);
        }
        Intent i = new Intent(this, MainActivity.class).setAction("cns.INSTALL").putExtra("url", url);
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
        s.commit(PendingIntent.getActivity(this, sid, i, f).getIntentSender());
      }
    } catch (Exception e) {
      h.post(() -> dire(url, "err"));
    }
  }

  @Override
  protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    String url = i.getStringExtra("url");
    if (url == null) return;
    int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1);
    if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
      startActivity((Intent) i.getParcelableExtra(Intent.EXTRA_INTENT));
    } else if (st == PackageInstaller.STATUS_SUCCESS) {
      paquets.edit().putString(url, i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)).apply();
      dire(url, "ouvrir");
    } else {
      dire(url, st == PackageInstaller.STATUS_FAILURE_ABORTED ? "installer" : "err");
    }
  }

  @Override
  public void onBackPressed() {
    if (w.canGoBack()) w.goBack(); else super.onBackPressed();
  }
}
