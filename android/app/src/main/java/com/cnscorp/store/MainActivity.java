package com.cnscorp.store;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.webkit.*;
import android.widget.Toast;
import java.util.HashMap;

public class MainActivity extends Activity {
  static final String SITE = "https://ilboudoregis1-maker.github.io/cns-store/";
  WebView w;
  DownloadManager dm;
  final Handler h = new Handler(Looper.getMainLooper());
  final HashMap<String, Long> ids = new HashMap<>();

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
    w = new WebView(this);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setUserAgentString(s.getUserAgentString() + " CNSStore");
    w.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        String u = r.getUrl().toString();
        if (u.startsWith("https://") && u.endsWith(".apk")) { telecharger(u); return true; }
        if (u.startsWith(SITE)) return false;
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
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

  int[] etat(long id) {
    try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(id))) {
      if (c == null || !c.moveToFirst()) return new int[] {DownloadManager.STATUS_FAILED, 0};
      long fait = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
      long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
      return new int[] {c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)), total > 0 ? (int) (fait * 100 / total) : 0};
    }
  }

  void dire(String url, String valeur) {
    w.evaluateJavascript("window.progres&&progres(" + org.json.JSONObject.quote(url) + ",'" + valeur + "')", null);
  }

  void telecharger(String url) {
    Long ancien = ids.get(url);
    if (ancien != null) {
      int st = etat(ancien)[0];
      if (st == DownloadManager.STATUS_SUCCESSFUL) { installer(ancien); return; }
      if (st != DownloadManager.STATUS_FAILED) return;
    }
    String nom = Uri.parse(url).getLastPathSegment();
    long id = dm.enqueue(new DownloadManager.Request(Uri.parse(url))
        .setTitle(nom)
        .setMimeType("application/vnd.android.package-archive")
        .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, System.currentTimeMillis() + "-" + nom));
    ids.put(url, id);
    suivre(url, id);
  }

  void suivre(String url, long id) {
    int[] e = etat(id);
    if (e[0] == DownloadManager.STATUS_SUCCESSFUL) { dire(url, "ok"); installer(id); }
    else if (e[0] == DownloadManager.STATUS_FAILED) dire(url, "err");
    else { dire(url, String.valueOf(e[1])); h.postDelayed(() -> suivre(url, id), 500); }
  }

  void installer(long id) {
    if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
      Toast.makeText(this, "Autorisez CNS Store, revenez puis touchez Installer", Toast.LENGTH_LONG).show();
      startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
      return;
    }
    Uri f = dm.getUriForDownloadedFile(id);
    if (f == null) return;
    startActivity(new Intent(Intent.ACTION_VIEW)
        .setDataAndType(f, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
  }

  @Override
  public void onBackPressed() {
    if (w.canGoBack()) w.goBack(); else super.onBackPressed();
  }

  @Override
  protected void onDestroy() {
    h.removeCallbacksAndMessages(null);
    super.onDestroy();
  }
}
