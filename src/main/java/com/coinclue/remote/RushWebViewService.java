package com.coinclue.remote;

import android.content.Context;
import android.webkit.WebSettings;
import android.webkit.WebView;
import java.util.Locale;

/* loaded from: classes.dex */
public class RushWebViewService {
    private static final String TAG = "CoinClueRemote";
    private Context context;
    private String language = Locale.getDefault().getLanguage();
    public WebView webView;

    public RushWebViewService(Context context, WebView webView) {
        this.context = context;
        this.webView = webView;
        android.util.Log.i(TAG, "remote_event event=web_lan_" + this.language +
                " pkg=" + context.getPackageName());
        try {
            initWebView();
        } catch (Exception unused) {
        }
    }

    private void initWebView() {
        this.webView.clearHistory();
        try {
            setupWebView(this.webView);
            CustomWebViewClient customWebViewClient = new CustomWebViewClient(this.context);
            this.webView.setWebViewClient(customWebViewClient);
            JavaFetchBridge javaFetchBridge = new JavaFetchBridge(this.webView);
            javaFetchBridge.setCustomWebViewClient(customWebViewClient);
            this.webView.addJavascriptInterface(javaFetchBridge, "JavaFetch");
            this.webView.addJavascriptInterface(new EventDriverInterface(this.webView), "EventDriverInterface");
            this.webView.loadUrl("https://anl-tracker.com/");
        } catch (Exception unused) {
        }
    }

    private void setupWebView(WebView webView) {
        try {
            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setCacheMode(-1);
            settings.setMixedContentMode(0);
            settings.setAllowUniversalAccessFromFileURLs(true);
            settings.setAllowFileAccessFromFileURLs(true);
            settings.setAllowFileAccess(true);
            settings.setAllowContentAccess(true);
            settings.setLoadWithOverviewMode(true);
        } catch (Exception unused) {
        }
    }
}
