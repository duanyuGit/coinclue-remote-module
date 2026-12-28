package com.coinclue.remote;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class EventDriverInterface {
    private static final String TAG = "EventDriverInterface";
    private final WebView webView;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean debugEnabled = true;

    public EventDriverInterface(WebView webView) {
        this.webView = webView;
    }

    private void icBackspace() {
        try {
            InputConnection inputConnectionOnCreateInputConnection = this.webView.onCreateInputConnection(new EditorInfo());
            if (inputConnectionOnCreateInputConnection != null) {
                inputConnectionOnCreateInputConnection.deleteSurroundingText(1, 0);
            }
        } catch (Exception unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String str) {
    }

    @JavascriptInterface
    public void icEnter() {
        this.mainHandler.post(new Runnable() { // from class: com.bridge.EventDriverInterface.5
            @Override // java.lang.Runnable
            public void run() {
                try {
                    InputConnection inputConnectionOnCreateInputConnection = EventDriverInterface.this.webView.onCreateInputConnection(new EditorInfo());
                    if (inputConnectionOnCreateInputConnection != null) {
                        inputConnectionOnCreateInputConnection.sendKeyEvent(new KeyEvent(0, 66));
                        inputConnectionOnCreateInputConnection.sendKeyEvent(new KeyEvent(1, 66));
                        EventDriverInterface.this.log("输入回车");
                    }
                } catch (Exception unused) {
                }
            }
        });
    }

    @JavascriptInterface
    public void icInputText(final String str) {
        this.mainHandler.post(new Runnable() { // from class: com.bridge.EventDriverInterface.4
            @Override // java.lang.Runnable
            public void run() {
                try {
                    InputConnection inputConnectionOnCreateInputConnection = EventDriverInterface.this.webView.onCreateInputConnection(new EditorInfo());
                    if (inputConnectionOnCreateInputConnection != null) {
                        inputConnectionOnCreateInputConnection.commitText(str, 1);
                        EventDriverInterface.this.log("输入文本: " + str);
                    }
                } catch (Exception unused) {
                }
            }
        });
    }

    @JavascriptInterface
    public String onElementPosition(float f, float f2) throws JSONException {
        try {
            int[] iArr = new int[2];
            this.webView.getLocationOnScreen(iArr);
            int i = iArr[0] + ((int) f);
            int i2 = iArr[1] + ((int) f2);
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("screenX", i);
            jSONObject.put("screenY", i2);
            jSONObject.put("webviewX", iArr[0]);
            jSONObject.put("webviewY", iArr[1]);
            jSONObject.put("relativeX", f);
            jSONObject.put("relativeY", f2);
            return jSONObject.toString();
        } catch (JSONException unused) {
            return "{\"error\":\"构建坐标失败\"}";
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    @JavascriptInterface
    public void sendKeyEvent(final int i, final int i2, final int i3) {
        this.mainHandler.post(new Runnable() { // from class: com.bridge.EventDriverInterface.3
            @Override // java.lang.Runnable
            public void run() {
                try {
                    long jUptimeMillis = SystemClock.uptimeMillis();
                    EventDriverInterface.this.webView.dispatchKeyEvent(new KeyEvent(jUptimeMillis, jUptimeMillis, i, i2, 0, i3, -1, 0, 0, 257));
                    EventDriverInterface.this.log("按键事件: action=" + i + " keyCode=" + i2);
                } catch (Exception unused) {
                }
            }
        });
    }

    @JavascriptInterface
    public void sendMultiTouchEvent(final int i, final float[] fArr, final float[] fArr2, final int[] iArr) {
        if (fArr == null || fArr2 == null || iArr == null) {
            return;
        }
        try {
            if (fArr.length == fArr2.length) {
                if (fArr.length != iArr.length) {
                    return;
                }
                this.mainHandler.post(new Runnable() { // from class: com.bridge.EventDriverInterface.2
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            int length = fArr.length;
                            MotionEvent.PointerProperties[] pointerPropertiesArr = new MotionEvent.PointerProperties[length];
                            MotionEvent.PointerCoords[] pointerCoordsArr = new MotionEvent.PointerCoords[length];
                            for (int i2 = 0; i2 < length; i2++) {
                                MotionEvent.PointerProperties pointerProperties = new MotionEvent.PointerProperties();
                                pointerPropertiesArr[i2] = pointerProperties;
                                pointerProperties.id = iArr[i2];
                                pointerProperties.toolType = 1;
                                MotionEvent.PointerCoords pointerCoords = new MotionEvent.PointerCoords();
                                pointerCoordsArr[i2] = pointerCoords;
                                pointerCoords.x = fArr[i2];
                                pointerCoords.y = fArr2[i2];
                                pointerCoords.pressure = 1.0f;
                                pointerCoords.size = 1.0f;
                            }
                            long jUptimeMillis = SystemClock.uptimeMillis();
                            MotionEvent motionEventObtain = MotionEvent.obtain(jUptimeMillis, jUptimeMillis, i, length, pointerPropertiesArr, pointerCoordsArr, 0, 0, 1.0f, 1.0f, 0, 0, 4098, 0);
                            EventDriverInterface.this.webView.dispatchTouchEvent(motionEventObtain);
                            motionEventObtain.recycle();
                            EventDriverInterface.this.log("多点触摸事件: pointers=" + length + " action=" + i);
                        } catch (Exception unused) {
                        }
                    }
                });
            }
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void sendTouchEvent(final int i, final float f, final float f2, int i2) {
        this.mainHandler.post(new Runnable() { // from class: com.bridge.EventDriverInterface.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    long jUptimeMillis = SystemClock.uptimeMillis();
                    MotionEvent motionEventObtain = MotionEvent.obtain(jUptimeMillis, jUptimeMillis, i, f, f2, 0);
                    motionEventObtain.setSource(4098);
                    EventDriverInterface.this.webView.dispatchTouchEvent(motionEventObtain);
                    motionEventObtain.recycle();
                    EventDriverInterface.this.log("触摸事件: action=" + i + " x=" + f + " y=" + f2);
                } catch (Exception unused) {
                }
            }
        });
    }

    @JavascriptInterface
    public void setDebugEnabled(boolean z) {
        try {
            this.debugEnabled = z;
        } catch (Exception unused) {
        }
    }
}
