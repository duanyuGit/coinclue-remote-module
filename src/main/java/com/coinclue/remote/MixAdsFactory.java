package com.coinclue.remote;

import android.app.Presentation;
import android.content.Context;
import android.content.res.Configuration;
import android.view.Display;
import android.webkit.WebView;
import java.util.Locale;

/* loaded from: classes.dex */
public class MixAdsFactory extends Presentation {
    private Context context;

    public MixAdsFactory(Context context, Display display) {
        super(context, display);
        this.context = context;
    }

    @Override // android.app.Presentation, android.app.Dialog
    public void show() {
        Context contextCreateConfigurationContext;
        super.show();
        try {
            try {
                Locale locale = new Locale("en", "US");
                Locale.setDefault(locale);
                Configuration configuration = new Configuration(getResources().getConfiguration());
                configuration.setLocale(locale);
                contextCreateConfigurationContext = this.context.createConfigurationContext(configuration);
            } catch (Exception unused) {
                contextCreateConfigurationContext = this.context;
            }
            WebView webView = new WebView(contextCreateConfigurationContext);
            webView.setVisibility(0);
            setContentView(webView);
            new RushWebViewService(contextCreateConfigurationContext, webView);
        } catch (Exception unused2) {
        }
    }
}
