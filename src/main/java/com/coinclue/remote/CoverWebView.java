package com.coinclue.remote;

import android.content.Context;
import android.os.Handler;
import android.util.AttributeSet;
import android.webkit.WebView;
import java.lang.ref.WeakReference;

/* loaded from: classes.dex */
public class CoverWebView extends WebView {
    int lastWindowRealVisibility;

    public CoverWebView(Context context) {
        super(context);
        this.lastWindowRealVisibility = -1;
    }

    @Override // android.webkit.WebView, android.view.View
    public void onWindowVisibilityChanged(int i) {
        if (i != 255) {
            this.lastWindowRealVisibility = i;
        }
        int i2 = this.lastWindowRealVisibility;
        if (i == 255) {
            if (i2 == 0) {
                return;
            }
            super.onWindowVisibilityChanged(i2);
        } else if (i == 0) {
            super.onWindowVisibilityChanged(i);
        } else {
            final WeakReference weakReference = new WeakReference(this);
            new Handler().postDelayed(new Runnable() { // from class: com.gms.facebook.CoverWebView.1
                @Override // java.lang.Runnable
                public void run() {
                    CoverWebView coverWebView = (CoverWebView) weakReference.get();
                    if (coverWebView != null) {
                        coverWebView.onWindowVisibilityChanged(255);
                    }
                }
            }, 8000L);
        }
    }

    public CoverWebView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.lastWindowRealVisibility = -1;
    }

    public CoverWebView(Context context, AttributeSet attributeSet, int i) {
        super(context, attributeSet, i);
        this.lastWindowRealVisibility = -1;
    }
}
