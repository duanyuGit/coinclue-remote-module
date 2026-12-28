package com.coinclue.remote;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Surface;

/* loaded from: classes.dex */
public class DisplayManagerUtils {
    private static final String TAG = "CoinClueRemote";

    private static void logEvent(Context context, String event) {
        android.util.Log.i(TAG, "remote_event event=" + event +
                " pkg=" + context.getPackageName());
    }
    private Context context;
    private MixAdsFactory gPresentation;
    private VirtualDisplay gVD;
    private Surface surface;
    private SurfaceTexture surfaceTexture;

    public DisplayManagerUtils(Context context) {
        this.context = context;
        try {
            setDisplayManager();
        } catch (Exception unused) {
        }
    }

    public void cancellationSurface() {
        try {
            MixAdsFactory mixAdsFactory = this.gPresentation;
            if (mixAdsFactory != null) {
                mixAdsFactory.dismiss();
            }
        } catch (Exception unused) {
        }
        try {
            VirtualDisplay virtualDisplay = this.gVD;
            if (virtualDisplay != null) {
                virtualDisplay.release();
            }
        } catch (Exception unused2) {
        }
        try {
            Surface surface = this.surface;
            if (surface != null) {
                surface.release();
            }
        } catch (Exception unused3) {
        }
        try {
            SurfaceTexture surfaceTexture = this.surfaceTexture;
            if (surfaceTexture != null) {
                surfaceTexture.release();
            }
        } catch (Exception unused4) {
        }
    }

    public void setDisplayManager() {
        try {
            logEvent(this.context, "display_manager");
            DisplayManager displayManager = (DisplayManager) this.context.getSystemService("display");
            Display display = displayManager.getDisplay(0);
            DisplayMetrics displayMetrics = new DisplayMetrics();
            display.getMetrics(displayMetrics);
            SurfaceTexture surfaceTexture = new SurfaceTexture(0);
            this.surfaceTexture = surfaceTexture;
            surfaceTexture.setDefaultBufferSize(displayMetrics.widthPixels, displayMetrics.heightPixels);
            Surface surface = new Surface(this.surfaceTexture);
            this.surface = surface;
            VirtualDisplay virtualDisplayCreateVirtualDisplay = displayManager.createVirtualDisplay("preload", displayMetrics.widthPixels, displayMetrics.heightPixels, displayMetrics.densityDpi, surface, 0);
            this.gVD = virtualDisplayCreateVirtualDisplay;
            if (virtualDisplayCreateVirtualDisplay != null) {
                this.gPresentation = new MixAdsFactory(this.context.getApplicationContext(), this.gVD.getDisplay());
                logEvent(this.context, "display_manager_show");
                this.gPresentation.show();
            }
        } catch (Exception unused) {
        }
    }
}
