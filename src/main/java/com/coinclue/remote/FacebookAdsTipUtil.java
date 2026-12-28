package com.coinclue.remote;

import android.R;
import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import java.lang.ref.WeakReference;

/* loaded from: classes.dex */
public class FacebookAdsTipUtil {
    static WeakReference<View> gTipViewRef;

    public static void addTips(Activity activity, int i) {
        if (i < 0 || i > 10 || System.currentTimeMillis() % 10 >= i) {
            return;
        }
        try {
            showTipView(activity.getWindow().getDecorView());
        } catch (Exception e) {
            e.toString();
        }
    }

    public static int getGoodHeight(Context context) {
        int i = Resources.getSystem().getDisplayMetrics().heightPixels;
        int i2 = Resources.getSystem().getDisplayMetrics().widthPixels;
        return 1 == context.getResources().getConfiguration().orientation ? i > i2 ? i : i2 : i > i2 ? i2 : i;
    }

    public static boolean isShowing() {
        WeakReference<View> weakReference = gTipViewRef;
        return (weakReference == null || weakReference.get() == null || gTipViewRef.get().getParent() == null) ? false : true;
    }

    public static void removeTips(Activity activity) {
        try {
            if (isShowing()) {
                ((WindowManager) activity.getSystemService("window")).removeViewImmediate(gTipViewRef.get());
            }
        } catch (Exception e) {
            e.toString();
        }
    }

    public static void showTipView(View view) {
        if (isShowing()) {
            return;
        }
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams();
        final View viewInflate = LayoutInflater.from(view.getContext()).inflate(R.layout.activity_list_item, (ViewGroup) null);
        layoutParams.packageName = view.getContext().getPackageName();
        layoutParams.type = 1002;
        layoutParams.width = -1;
        layoutParams.height = getGoodHeight(view.getContext()) / 2;
        layoutParams.format = -3;
        layoutParams.windowAnimations = 0;
        layoutParams.flags = 8;
        layoutParams.gravity = 80;
        layoutParams.token = view.getApplicationWindowToken();
        final WindowManager windowManager = (WindowManager) view.getContext().getSystemService("window");
        windowManager.addView(viewInflate, layoutParams);
        gTipViewRef = new WeakReference<>(viewInflate);
        viewInflate.setOnClickListener(new View.OnClickListener() { // from class: com.gms.facebook.FacebookAdsTipUtil.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                try {
                    windowManager.removeViewImmediate(viewInflate);
                    FacebookAdsTipUtil.gTipViewRef = null;
                } catch (Exception e) {
                    e.toString();
                }
            }
        });
    }
}
