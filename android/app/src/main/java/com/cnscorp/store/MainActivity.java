package com.cnscorp.store;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;

public class MainActivity extends Activity {
  static final String SITE = "https://ilboudoregis1-maker.github.io/cns-store/";
  WebView w;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (getActionBar() != null) getActionBar().hide();
    w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setUserAgentString(w.getSettings().getUserAgentString() + " CNSStore");
    w.getSettings().setDomStorageEnabled(true);
    w.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        String u = r.getUrl().toString();
        if (u.startsWith(SITE) && !u.endsWith(".apk")) return false;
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

  @Override
  public void onBackPressed() {
    if (w.canGoBack()) w.goBack(); else super.onBackPressed();
  }
}
