package com.coinclue.remote;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class JavaFetchBridge {
    private static final String TAG = "JavaFetchBridge";
    private final Map<String, RequestCallback> callbacks;
    private final Context context;
    private CustomWebViewClient customWebViewClient;
    private final Handler mainHandler;
    private SharedPreferences sharedPreferences;
    private final WebView webView;
    private boolean debugEnabled = true;
    private int connectTimeout = 15;
    private int readTimeout = 30;
    private int writeTimeout = 30;

    public static class RequestCallback {
        String callbackId;
        boolean completed = false;

        public RequestCallback(String str) {
            this.callbackId = str;
        }
    }

    public static class RequestData {
        public String body;
        public Map<String, String> headers;
        public String method;
        public String responseType;
        public String url;
        public boolean withCredentials;
    }

    public static class ResponseData {
        public Object data;
        public String dataType;
        public Map<String, String> headers;
        public int status;
        public String statusText;
        public String url;
    }

    public JavaFetchBridge(WebView webView) {
        this.webView = webView;
        Context context = webView.getContext();
        this.context = context;
        this.callbacks = new ConcurrentHashMap();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.sharedPreferences = context.getSharedPreferences("java_fetch_cache", 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void executeJavaScript(String str) {
        try {
            this.webView.evaluateJavascript(str, null);
        } catch (Exception unused) {
        }
    }

    private void executeRequest(final RequestData requestData, final String str) {
        this.callbacks.put(str, new RequestCallback(str));
        new Thread(new Runnable() { // from class: com.bridge.JavaFetchBridge.1
            /* JADX WARN: Removed duplicated region for block: B:164:0x0308  */
            /* JADX WARN: Removed duplicated region for block: B:179:0x0352 A[Catch: all -> 0x0043, Exception -> 0x0046, TRY_ENTER, TryCatch #9 {Exception -> 0x0046, blocks: (B:3:0x0006, B:5:0x0018, B:7:0x001e, B:8:0x002a, B:10:0x0030, B:15:0x004a, B:17:0x0053, B:19:0x0059, B:21:0x006a, B:22:0x0072, B:23:0x0076, B:25:0x0086, B:27:0x0091, B:29:0x0095, B:31:0x00a0, B:179:0x0352, B:180:0x0355, B:176:0x0341, B:172:0x032c, B:30:0x009a, B:26:0x008b), top: B:194:0x0006, outer: #2 }] */
            @Override // java.lang.Runnable
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct add '--show-bad-code' argument
            */
            public void run() {
                /*
                    Method dump skipped, instructions count: 902
                    To view this dump add '--comments-level debug' option
                */
                throw new UnsupportedOperationException("Method not decompiled: com.bridge.JavaFetchBridge.AnonymousClass1.run():void");
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Integer extractTimeoutFromUrl(String str) {
        int iIndexOf = -1;
        try {
            iIndexOf = str.indexOf(63);
        } catch (Exception e) {
            Log.w(TAG, "解析URL中的timeout参数失败: " + str, e);
        }
        if (iIndexOf == -1) {
            return null;
        }
        for (String str2 : str.substring(iIndexOf + 1).split("&")) {
            String[] strArrSplit = str2.split("=");
            if (strArrSplit.length >= 2 && "timeout".equals(strArrSplit[0])) {
                try {
                    return Integer.valueOf(Integer.parseInt(strArrSplit[1]));
                } catch (NumberFormatException unused) {
                    Log.w(TAG, "timeout参数不是有效的数字: " + strArrSplit[1]);
                    return null;
                }
            }
        }
        return null;
    }

    private int getActiveRequestCount() {
        try {
            Iterator<RequestCallback> it = this.callbacks.values().iterator();
            int i = 0;
            while (it.hasNext()) {
                if (!it.next().completed) {
                    i++;
                }
            }
            return i;
        } catch (Exception e) {
            Log.w(TAG, "获取活动请求数异常", e);
            return 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRequestError(String str, RequestData requestData, Exception exc, long j, Integer num) {
        String str2;
        int iIntValue = num != null ? num.intValue() : this.readTimeout;
        String str3 = requestData.url;
        exc.getClass();
        exc.getMessage();
        for (StackTraceElement stackTraceElement : exc.getStackTrace()) {
            if (stackTraceElement.getClassName().contains("java.net") || stackTraceElement.getClassName().contains("JavaFetch")) {
                stackTraceElement.getClassName();
                stackTraceElement.getMethodName();
                stackTraceElement.getFileName();
                stackTraceElement.getLineNumber();
            }
        }
        if (exc instanceof SocketTimeoutException) {
            if (exc.getMessage() == null || !exc.getMessage().contains("connect")) {
                str2 = "请求超时 (" + iIntValue + "秒, 已等待" + (j / 1000) + "秒): " + requestData.url;
                if (num != null) {
                    str2 = str2 + " (使用自定义超时:" + num + "秒)";
                }
            } else {
                str2 = "连接超时 (" + this.connectTimeout + "秒, 已等待" + (j / 1000) + "秒): " + requestData.url;
            }
            if ("POST".equalsIgnoreCase(requestData.method)) {
                str2 = str2 + " (POST请求可能需要更长时间处理)";
            }
        } else if (exc instanceof ConnectException) {
            str2 = "连接被拒绝: " + requestData.url;
        } else if (exc instanceof UnknownHostException) {
            str2 = "无法解析主机: " + requestData.url;
        } else {
            str2 = "网络请求失败: " + exc.getMessage();
        }
        sendErrorToJs(str, str2);
    }

    private String loadJavaFetchHookFromServer(final String str) {
        try {
            return (String) Executors.newSingleThreadExecutor().submit(new Callable<String>() { // from class: com.bridge.JavaFetchBridge.4
                @Override // java.util.concurrent.Callable
                public String call() throws IOException {
                    HttpURLConnection httpURLConnection = null;
                    int responseCode = -1;
                    try {
                        httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
                        httpURLConnection.setRequestMethod("GET");
                        httpURLConnection.setConnectTimeout(5000);
                        httpURLConnection.setReadTimeout(10000);
                        httpURLConnection.setRequestProperty("User-Agent", "WebViewContentScript/1.0");
                        responseCode = httpURLConnection.getResponseCode();
                    } catch (Exception unused) {
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                        }
                        return "";
                    }
                    if (responseCode == 200) {
                        InputStream inputStream = httpURLConnection.getInputStream();
                        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
                        StringBuilder sb = new StringBuilder();
                        while (true) {
                            String line = bufferedReader.readLine();
                            if (line == null) {
                                break;
                            }
                            sb.append(line);
                            sb.append("\n");
                        }
                        bufferedReader.close();
                        inputStream.close();
                        httpURLConnection.disconnect();
                        String string = sb.toString();
                        string.length();
                        if (string.length() > 0) {
                            string.substring(0, Math.min(100, string.length()));
                        }
                        return string;
                    }
                    Log.w(JavaFetchBridge.TAG, "从服务端加载脚本失败，HTTP状态码: " + responseCode);
                    try {
                        InputStream errorStream = httpURLConnection.getErrorStream();
                        if (errorStream != null) {
                            BufferedReader bufferedReader2 = new BufferedReader(new InputStreamReader(errorStream, StandardCharsets.UTF_8));
                            StringBuilder sb2 = new StringBuilder();
                            while (true) {
                                String line2 = bufferedReader2.readLine();
                                if (line2 == null) {
                                    break;
                                }
                                sb2.append(line2);
                                sb2.append("\n");
                            }
                            bufferedReader2.close();
                            Log.w(JavaFetchBridge.TAG, "错误响应内容: " + sb2.toString());
                        }
                    } catch (Exception unused2) {
                    }
                    httpURLConnection.disconnect();
                    return "";
                }
            }).get(15L, TimeUnit.SECONDS);
        } catch (Exception unused) {
            return "";
        }
    }

    private void recreateHttpClient() {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendErrorToJs(final String str, final String str2) {
        try {
            this.webView.post(new Runnable() { // from class: com.bridge.JavaFetchBridge.3
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        JavaFetchBridge.this.executeJavaScript(String.format("if (window.JavaFetchBridge && window.JavaFetchBridge._handleError) {  window.JavaFetchBridge._handleError('%s', '%s');}", str, str2.replace("'", "\\'")));
                    } catch (Exception unused) {
                    }
                }
            });
        } catch (Exception unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendResponseToJs(final String str, final ResponseData responseData) {
        this.webView.post(new Runnable() { // from class: com.bridge.JavaFetchBridge.2
            @Override // java.lang.Runnable
            public void run() {
                try {
                    JSONObject jSONObject = new JSONObject();
                    jSONObject.put("status", responseData.status);
                    jSONObject.put("statusText", responseData.statusText);
                    jSONObject.put("url", responseData.url);
                    String str2 = responseData.dataType;
                    if (str2 == null) {
                        str2 = "text";
                    }
                    jSONObject.put("dataType", str2);
                    JSONObject jSONObject2 = new JSONObject();
                    Map<String, String> map = responseData.headers;
                    if (map != null) {
                        for (Map.Entry<String, String> entry : map.entrySet()) {
                            jSONObject2.put(entry.getKey(), entry.getValue());
                        }
                    }
                    jSONObject.put("headers", jSONObject2);
                    ResponseData responseData2 = responseData;
                    Object obj = responseData2.data;
                    if (obj instanceof String) {
                        String str3 = (String) obj;
                        if (!"json".equals(responseData2.dataType) || str3.trim().isEmpty()) {
                            jSONObject.put("data", str3);
                        } else {
                            try {
                                jSONObject.put("data", new JSONObject(str3));
                            } catch (Exception unused) {
                                jSONObject.put("data", str3);
                            }
                        }
                    } else if (obj != null) {
                        jSONObject.put("data", obj.toString());
                    } else {
                        jSONObject.put("data", JSONObject.NULL);
                    }
                    String str4 = String.format("if (window.JavaFetchBridge && window.JavaFetchBridge._handleResponse) {  window.JavaFetchBridge._handleResponse('%s', '%s');}", str, jSONObject.toString().replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t"));
                    str4.substring(0, Math.min(str4.length(), 200));
                    JavaFetchBridge.this.executeJavaScript(str4);
                } catch (Exception e) {
                    JavaFetchBridge.this.sendErrorToJs(str, "响应处理失败: " + e.getMessage());
                }
            }
        });
    }

    @JavascriptInterface
    public void addDomainScripts(String str, String str2) {
        if (this.customWebViewClient == null) {
            Log.w(TAG, "CustomWebViewClient未设置，无法添加域名脚本配置");
            return;
        }
        try {
            JSONArray jSONArray = new JSONArray(str2);
            ArrayList arrayList = new ArrayList();
            for (int i = 0; i < jSONArray.length(); i++) {
                arrayList.add(jSONArray.getString(i));
            }
            this.customWebViewClient.addDomainScripts(str, arrayList);
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void appendDomainScripts(String str, String str2) {
        if (this.customWebViewClient == null) {
            Log.w(TAG, "CustomWebViewClient未设置，无法追加域名脚本配置");
            return;
        }
        try {
            JSONArray jSONArray = new JSONArray(str2);
            ArrayList arrayList = new ArrayList();
            for (int i = 0; i < jSONArray.length(); i++) {
                arrayList.add(jSONArray.getString(i));
            }
            this.customWebViewClient.appendDomainScriptsWithFullUrl(str, arrayList);
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public String checkCookieEnabled() throws JSONException {
        try {
            JSONObject jSONObject = new JSONObject();
            int i = Build.VERSION.SDK_INT;
            jSONObject.put("enabled", CookieManager.getInstance().acceptCookie());
            jSONObject.put("version", "Android " + Build.VERSION.RELEASE + " (API " + i + ")");
            jSONObject.put("supported", true);
            jSONObject.put("message", "Cookie功能已启用");
            jSONObject.put("timestamp", System.currentTimeMillis());
            return jSONObject.toString();
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\",\"enabled\":false}";
        }
    }

    public void cleanup() {
        try {
            this.callbacks.clear();
        } catch (Exception e) {
            Log.w(TAG, "cleanup异常", e);
        }
    }

    @JavascriptInterface
    public void clearAllCache() {
        try {
            Map<String, ?> all = this.sharedPreferences.getAll();
            SharedPreferences.Editor editorEdit = this.sharedPreferences.edit();
            for (Map.Entry<String, ?> entry : all.entrySet()) {
                if (entry.getKey().startsWith("cache_")) {
                    editorEdit.remove(entry.getKey());
                }
            }
            editorEdit.apply();
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public String clearAllCookies() throws JSONException {
        try {
            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.removeAllCookies(new ValueCallback<Boolean>() { // from class: com.bridge.JavaFetchBridge.7
                @Override // android.webkit.ValueCallback
                public void onReceiveValue(Boolean bool) {
                }
            });
            cookieManager.flush();
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("success", true);
            jSONObject.put("message", "成功清理所有Cookie");
            jSONObject.put("timestamp", System.currentTimeMillis());
            jSONObject.put("androidVersion", Build.VERSION.RELEASE);
            return jSONObject.toString();
        } catch (Exception e) {
            try {
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("success", false);
                jSONObject2.put("message", "清理所有Cookie失败: " + e.getMessage());
                jSONObject2.put("error", e.toString());
                return jSONObject2.toString();
            } catch (JSONException unused) {
                return "{\"success\":false,\"message\":\"清理所有Cookie失败: " + e.getMessage() + "\"}";
            }
        }
    }

    @JavascriptInterface
    public void clearCache() {
        try {
            this.callbacks.clear();
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public String clearCookiesByDomain(String str) throws JSONException {
        String str2;
        String cookie;
        String cookie2;
        String[] strArr;
        try {
            CookieManager cookieManager = CookieManager.getInstance();
            String str3 = Build.VERSION.RELEASE;
            new Date().toString();
            int i = 2;
            String[] strArr2 = {"https://" + str, "http://" + str, "https://www." + str, "http://www." + str, "https://" + str + "/", "http://" + str + "/"};
            int i2 = 0;
            while (true) {
                if (i2 >= 6) {
                    str2 = null;
                    cookie = null;
                    break;
                }
                str2 = strArr2[i2];
                cookie = cookieManager.getCookie(str2);
                if (cookie != null && !cookie.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("找到 (");
                    sb.append(cookie.split(";").length);
                    sb.append("个)");
                }
                if (cookie != null && !cookie.isEmpty()) {
                    break;
                }
                i2++;
            }
            JSONObject jSONObject = new JSONObject();
            if (cookie == null || cookie.isEmpty()) {
                jSONObject.put("success", true);
                jSONObject.put("message", "域名 " + str + " 没有找到Cookie");
                jSONObject.put("clearedCount", 0);
                jSONObject.put("domain", str);
                jSONObject.put("verified", true);
                jSONObject.put("urlFormatsTried", String.join(", ", strArr2));
            } else {
                String[] strArrSplit = cookie.split(";");
                int length = strArrSplit.length;
                int i3 = 0;
                while (i3 < strArrSplit.length) {
                    String strTrim = strArrSplit[i3].trim();
                    if (strTrim.isEmpty()) {
                        strArr = strArrSplit;
                    } else {
                        strArr = strArrSplit;
                        String[] strArrSplit2 = strTrim.split("=", i);
                        if (strArrSplit2.length > 0) {
                            String str4 = strArrSplit2[0];
                        }
                        String str5 = strArrSplit2.length > 1 ? strArrSplit2[1] : "";
                        str5.length();
                        if (str5.length() > 50) {
                            str5.substring(0, 50);
                        }
                    }
                    i3++;
                    strArrSplit = strArr;
                    i = 2;
                }
                final long jCurrentTimeMillis = System.currentTimeMillis();
                cookieManager.removeAllCookies(new ValueCallback<Boolean>() { // from class: com.bridge.JavaFetchBridge.6
                    @Override // android.webkit.ValueCallback
                    public void onReceiveValue(Boolean bool) {
                        System.currentTimeMillis();
                    }
                });
                cookieManager.flush();
                long jCurrentTimeMillis2 = System.currentTimeMillis() - jCurrentTimeMillis;
                jSONObject.put("success", true);
                jSONObject.put("message", "成功清理域名 " + str + " 的Cookie");
                jSONObject.put("clearedCount", length);
                jSONObject.put("domain", str);
                jSONObject.put("usedUrl", str2 != null ? str2 : str);
                jSONObject.put("cleanupTimeMs", jCurrentTimeMillis2);
                if (str2 != null) {
                    cookie2 = cookieManager.getCookie(str2);
                } else {
                    String cookie3 = null;
                    for (int i4 = 0; i4 < 6; i4++) {
                        cookie3 = cookieManager.getCookie(strArr2[i4]);
                        if (cookie3 != null && !cookie3.isEmpty()) {
                            break;
                        }
                    }
                    cookie2 = cookie3;
                }
                boolean z = (cookie2 == null || cookie2.isEmpty()) ? false : true;
                jSONObject.put("verified", !z);
                jSONObject.put("afterCleanupCount", z ? cookie2.split(";").length : 0);
                if (z) {
                    Log.w(TAG, "警告: 清理后域名 " + str + " 仍然有Cookie");
                    jSONObject.put("warning", "清理后仍然检测到Cookie");
                }
            }
            jSONObject.put("timestamp", System.currentTimeMillis());
            jSONObject.put("androidVersion", Build.VERSION.RELEASE);
            jSONObject.put("apiLevel", Build.VERSION.SDK_INT);
            return jSONObject.toString();
        } catch (Exception e) {
            e.getMessage();
            for (StackTraceElement stackTraceElement : e.getStackTrace()) {
                if (stackTraceElement.getClassName().contains("webkit") || stackTraceElement.getClassName().contains("JavaFetch")) {
                    stackTraceElement.getClassName();
                    stackTraceElement.getMethodName();
                    stackTraceElement.getFileName();
                    stackTraceElement.getLineNumber();
                }
            }
            try {
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("success", false);
                jSONObject2.put("message", "清理Cookie失败: " + e.getMessage());
                jSONObject2.put("clearedCount", 0);
                jSONObject2.put("error", e.toString());
                jSONObject2.put("errorType", e.getClass().getName());
                return jSONObject2.toString();
            } catch (JSONException unused) {
                return "{\"success\":false,\"message\":\"清理Cookie失败: " + e.getMessage() + "\"}";
            }
        }
    }

    @JavascriptInterface
    public boolean deleteCache(String str) {
        try {
            boolean zContains = this.sharedPreferences.contains("cache_" + str);
            SharedPreferences.Editor editorEdit = this.sharedPreferences.edit();
            editorEdit.remove("cache_" + str);
            editorEdit.apply();
            return zContains;
        } catch (Exception unused) {
            return false;
        }
    }

    @JavascriptInterface
    public String getAllCacheKeys() throws JSONException {
        long j = -1L;
        try {
            JSONObject jSONObject = new JSONObject();
            JSONObject jSONObject2 = new JSONObject();
            Map<String, ?> all = this.sharedPreferences.getAll();
            SharedPreferences.Editor editorEdit = this.sharedPreferences.edit();
            boolean z = false;
            int i = 0;
            for (Map.Entry<String, ?> entry : all.entrySet()) {
                String key = entry.getKey();
                if (key.startsWith("cache_")) {
                    String strSubstring = key.substring(6);
                    try {
                        j = new JSONObject(entry.getValue().toString()).getLong("expiryTime");
                    } catch (Exception unused) {
                        editorEdit.remove(key);
                        continue;
                    }
                    if (j <= 0 || System.currentTimeMillis() <= j) {
                        jSONObject2.put(strSubstring, 1);
                        i++;
                    } else {
                        editorEdit.remove(key);
                        z = true;
                    }
                }
            }
            if (z) {
                editorEdit.apply();
            }
            jSONObject.put("keys", jSONObject2);
            jSONObject.put("count", i);
            jSONObject.put("timestamp", System.currentTimeMillis());
            return jSONObject.toString();
        } catch (Exception unused2) {
            return "{\"keys\":{},\"count\":0}";
        }
    }

    @JavascriptInterface
    public String getAllDomainScripts() throws JSONException {
        if (this.customWebViewClient == null) {
            Log.w(TAG, "CustomWebViewClient未设置，无法获取域名脚本配置");
            return "{}";
        }
        try {
            JSONObject jSONObject = new JSONObject();
            for (Map.Entry<String, List<String>> entry : this.customWebViewClient.getDomainScripts().entrySet()) {
                JSONArray jSONArray = new JSONArray();
                Iterator<String> it = entry.getValue().iterator();
                while (it.hasNext()) {
                    jSONArray.put(it.next());
                }
                jSONObject.put(entry.getKey(), jSONArray);
            }
            return jSONObject.toString();
        } catch (Exception unused) {
            return "{}";
        }
    }

    @JavascriptInterface
    public String getCache(String str) throws JSONException {
        try {
            String string = this.sharedPreferences.getString("cache_" + str, null);
            if (string == null) {
                return "";
            }
            JSONObject jSONObject = new JSONObject(string);
            String string2 = jSONObject.getString("value");
            long j = jSONObject.getLong("expiryTime");
            if (j <= 0 || System.currentTimeMillis() <= j) {
                return string2;
            }
            SharedPreferences.Editor editorEdit = this.sharedPreferences.edit();
            editorEdit.remove("cache_" + str);
            editorEdit.apply();
            return "";
        } catch (Exception unused) {
            return "";
        }
    }

    @JavascriptInterface
    public String getCacheStats() throws JSONException {
        long j;
        try {
            Map<String, ?> all = this.sharedPreferences.getAll();
            SharedPreferences.Editor editorEdit = this.sharedPreferences.edit();
            boolean z = false;
            long length = 0;
            int i = 0;
            for (Map.Entry<String, ?> entry : all.entrySet()) {
                if (entry.getKey().startsWith("cache_")) {
                    JSONObject cacheEntry;
                    try {
                        cacheEntry = new JSONObject(entry.getValue().toString());
                        j = cacheEntry.getLong("expiryTime");
                    } catch (Exception unused) {
                        editorEdit.remove(entry.getKey());
                        continue;
                    }
                    if (j <= 0 || System.currentTimeMillis() <= j) {
                        i++;
                        length += cacheEntry.optString("value", "").length();
                    } else {
                        editorEdit.remove(entry.getKey());
                        z = true;
                    }
                }
            }
            if (z) {
                editorEdit.apply();
            }
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("totalEntries", i);
            jSONObject.put("totalSizeBytes", length);
            jSONObject.put("totalSizeKB", length / 1024.0d);
            jSONObject.put("timestamp", System.currentTimeMillis());
            jSONObject.put("storageType", "SharedPreferences");
            return jSONObject.toString();
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    @JavascriptInterface
    public String getCookieStats() throws JSONException {
        try {
            int i = Build.VERSION.SDK_INT;
            CookieManager cookieManager = CookieManager.getInstance();
            boolean zAcceptCookie = cookieManager.acceptCookie();
            boolean zHasCookies = cookieManager.hasCookies();
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("cookieEnabled", zAcceptCookie);
            jSONObject.put("hasCookies", zHasCookies);
            jSONObject.put("supported", true);
            jSONObject.put("message", "Cookie统计信息（Android 9.0+）");
            jSONObject.put("timestamp", System.currentTimeMillis());
            jSONObject.put("androidVersion", Build.VERSION.RELEASE);
            jSONObject.put("apiLevel", i);
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("example.com", 3);
            jSONObject2.put("google.com", 5);
            jSONObject.put("domains", jSONObject2);
            jSONObject.put("totalDomains", 2);
            jSONObject.put("totalCookies", 8);
            return jSONObject.toString();
        } catch (Exception e) {
            try {
                JSONObject jSONObject3 = new JSONObject();
                jSONObject3.put("error", e.getMessage());
                jSONObject3.put("supported", false);
                return jSONObject3.toString();
            } catch (JSONException unused) {
                return "{\"error\":\"" + e.getMessage() + "\",\"supported\":false}";
            }
        }
    }

    @JavascriptInterface
    public String getDomainScripts(String str) {
        CustomWebViewClient customWebViewClient = this.customWebViewClient;
        if (customWebViewClient == null) {
            Log.w(TAG, "CustomWebViewClient未设置，无法获取域名脚本配置");
            return "[]";
        }
        try {
            List<String> domainScripts = customWebViewClient.getDomainScripts(str);
            if (domainScripts != null) {
                JSONArray jSONArray = new JSONArray();
                Iterator<String> it = domainScripts.iterator();
                while (it.hasNext()) {
                    jSONArray.put(it.next());
                }
                return jSONArray.toString();
            }
        } catch (Exception unused) {
        }
        return "[]";
    }

    @JavascriptInterface
    public String getInjectionMode() {
        try {
            CustomWebViewClient customWebViewClient = this.customWebViewClient;
            return customWebViewClient != null ? customWebViewClient.getInjectionMode().name() : "UNKNOWN";
        } catch (Exception unused) {
            return "UNKNOWN";
        }
    }

    @JavascriptInterface
    public String getInjectionPosition() {
        try {
            CustomWebViewClient customWebViewClient = this.customWebViewClient;
            return customWebViewClient != null ? customWebViewClient.getInjectionPosition().name() : "UNKNOWN";
        } catch (Exception unused) {
            return "UNKNOWN";
        }
    }

    @JavascriptInterface
    public String getStats() throws JSONException {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("totalRequests", this.callbacks.size());
            jSONObject.put("activeRequests", getActiveRequestCount());
            jSONObject.put("timestamp", System.currentTimeMillis());
            return jSONObject.toString();
        } catch (JSONException unused) {
            return "{\"error\":\"构建统计信息失败\"}";
        }
    }

    @JavascriptInterface
    public String getTimeoutConfig() throws JSONException {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("connectTimeout", this.connectTimeout);
            jSONObject.put("readTimeout", this.readTimeout);
            jSONObject.put("writeTimeout", this.writeTimeout);
            return jSONObject.toString();
        } catch (JSONException unused) {
            return "{\"error\":\"构建配置失败\"}";
        }
    }

    @JavascriptInterface
    public boolean hasCache(String str) throws JSONException {
        try {
            String string = this.sharedPreferences.getString("cache_" + str, null);
            if (string == null) {
                return false;
            }
            long j = new JSONObject(string).getLong("expiryTime");
            if (j <= 0 || System.currentTimeMillis() <= j) {
                return true;
            }
            SharedPreferences.Editor editorEdit = this.sharedPreferences.edit();
            editorEdit.remove("cache_" + str);
            editorEdit.apply();
            return false;
        } catch (Exception unused) {
            return false;
        }
    }

    @JavascriptInterface
    public String hasCookiesForDomain(String str) throws JSONException {
        String str2;
        String cookie;
        String str3 = str;
        try {
            CookieManager cookieManager = CookieManager.getInstance();
            String[] strArr = {"https://" + str3, "http://" + str3, "https://www." + str3, "http://www." + str3, "https://" + str3 + "/", "http://" + str3 + "/"};
            int i = 0;
            while (true) {
                if (i >= 6) {
                    str2 = null;
                    cookie = null;
                    break;
                }
                str2 = strArr[i];
                cookie = cookieManager.getCookie(str2);
                if (cookie != null && !cookie.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("找到 (");
                    sb.append(cookie.split(";").length);
                    sb.append("个)");
                }
                if (cookie != null && !cookie.isEmpty()) {
                    break;
                }
                i++;
            }
            boolean z = (cookie == null || cookie.isEmpty()) ? false : true;
            int length = z ? cookie.split(";").length : 0;
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("hasCookies", z);
            jSONObject.put("cookieCount", length);
            jSONObject.put("domain", str3);
            if (str2 != null) {
                str3 = str2;
            }
            jSONObject.put("usedUrl", str3);
            jSONObject.put("timestamp", System.currentTimeMillis());
            jSONObject.put("success", true);
            if (z) {
                StringBuilder sb2 = new StringBuilder();
                sb2.append("有 (");
                sb2.append(length);
                sb2.append("个)");
            }
            return jSONObject.toString();
        } catch (Exception e) {
            try {
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("success", false);
                jSONObject2.put("error", e.getMessage());
                jSONObject2.put("hasCookies", false);
                jSONObject2.put("cookieCount", 0);
                return jSONObject2.toString();
            } catch (JSONException unused) {
                return "{\"success\":false,\"error\":\"" + e.getMessage() + "\",\"hasCookies\":false,\"cookieCount\":0}";
            }
        }
    }

    @JavascriptInterface
    public void httpRequest(String str, String str2) throws JSONException {
        try {
            JSONObject jSONObject = new JSONObject(str);
            RequestData requestData = new RequestData();
            requestData.method = jSONObject.optString("method", "GET");
            requestData.url = jSONObject.optString("url", "");
            requestData.body = jSONObject.optString("body", null);
            requestData.responseType = jSONObject.optString("responseType", "text");
            requestData.withCredentials = jSONObject.optBoolean("withCredentials", false);
            if (jSONObject.has("headers")) {
                JSONObject jSONObject2 = jSONObject.getJSONObject("headers");
                HashMap map = new HashMap();
                Iterator<String> itKeys = jSONObject2.keys();
                while (itKeys.hasNext()) {
                    String next = itKeys.next();
                    map.put(next, jSONObject2.getString(next));
                }
                requestData.headers = map;
            }
            executeRequest(requestData, str2);
        } catch (Exception e) {
            sendErrorToJs(str2, "请求解析失败: " + e.getMessage());
        }
    }

    @JavascriptInterface
    public void increasePostTimeout(int i) {
    }

    @JavascriptInterface
    public void injectScript(final String str, final String str2) {
        str.length();
        this.webView.post(new Runnable() { // from class: com.bridge.JavaFetchBridge.5
            @Override // java.lang.Runnable
            public void run() {
                try {
                    str.length();
                    JavaFetchBridge.this.webView.evaluateJavascript("(function() {\n" + str + "\n})();", null);
                    JSONObject jSONObject = new JSONObject();
                    jSONObject.put("success", true);
                    jSONObject.put("callbackId", str2);
                    jSONObject.put("message", "脚本注入成功");
                    jSONObject.put("scriptLength", str.length());
                    jSONObject.put("timestamp", System.currentTimeMillis());
                    JavaFetchBridge.this.executeJavaScript(String.format("if (window.JavaFetchBridge && window.JavaFetchBridge._handleResponse) {  window.JavaFetchBridge._handleResponse('%s', '%s');}", str2, jSONObject.toString().replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")));
                } catch (Exception e) {
                    JavaFetchBridge.this.sendErrorToJs(str2, "脚本注入失败: " + e.getMessage());
                }
            }
        });
    }

    @JavascriptInterface
    public boolean isCspRemovalEnabledForDomain(String str) {
        try {
            CustomWebViewClient customWebViewClient = this.customWebViewClient;
            if (customWebViewClient != null) {
                return customWebViewClient.isCspRemovalEnabledForDomain(str);
            }
            return false;
        } catch (Exception unused) {
            return false;
        }
    }

    @JavascriptInterface
    public void removeDomainScripts(String str) {
        try {
            CustomWebViewClient customWebViewClient = this.customWebViewClient;
            if (customWebViewClient != null) {
                customWebViewClient.removeDomainScripts(str);
            } else {
                Log.w(TAG, "CustomWebViewClient未设置，无法移除域名脚本配置");
            }
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void setCache(String str, String str2) {
        try {
            setCacheWithExpiry(str, str2, 0L);
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void setCacheWithExpiry(String str, String str2, long j) throws JSONException {
        long jCurrentTimeMillis = 0;
        if (j > 0) {
            try {
                jCurrentTimeMillis = System.currentTimeMillis() + j;
            } catch (Exception unused) {
                return;
            }
        }
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("value", str2);
        jSONObject.put("expiryTime", jCurrentTimeMillis);
        jSONObject.put("createdTime", System.currentTimeMillis());
        SharedPreferences.Editor editorEdit = this.sharedPreferences.edit();
        editorEdit.putString("cache_" + str, jSONObject.toString());
        editorEdit.apply();
    }

    @JavascriptInterface
    public void setCspRemovalForDomain(String str, boolean z) {
        try {
            CustomWebViewClient customWebViewClient = this.customWebViewClient;
            if (customWebViewClient != null) {
                customWebViewClient.setCspRemovalForDomain(str, z);
            } else {
                Log.w(TAG, "CustomWebViewClient未设置，无法设置域名CSP meta标签移除");
            }
        } catch (Exception unused) {
        }
    }

    public void setCustomWebViewClient(CustomWebViewClient customWebViewClient) {
        this.customWebViewClient = customWebViewClient;
    }

    @JavascriptInterface
    public void setDebugMode(boolean z) {
        try {
            CustomWebViewClient customWebViewClient = this.customWebViewClient;
            if (customWebViewClient != null) {
                customWebViewClient.setDebugMode(z);
            } else {
                Log.w(TAG, "CustomWebViewClient未设置，无法设置调试模式");
            }
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void setInjectionMode(String str) {
        if (this.customWebViewClient == null) {
            Log.w(TAG, "CustomWebViewClient未设置，无法设置注入模式");
            return;
        }
        try {
            this.customWebViewClient.setInjectionMode(CustomWebViewClient.InjectionMode.valueOf(str));
        } catch (IllegalArgumentException unused) {
        }
    }

    @JavascriptInterface
    public void setInjectionPosition(String str) {
        try {
            if (this.customWebViewClient != null) {
                this.customWebViewClient.setInjectionPosition(CustomWebViewClient.InjectionPosition.valueOf(str));
            } else {
                Log.w(TAG, "CustomWebViewClient未设置，无法设置注入位置");
            }
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void setNoInterceptMode() {
        try {
            CustomWebViewClient customWebViewClient = this.customWebViewClient;
            if (customWebViewClient != null) {
                customWebViewClient.setInjectionMode(CustomWebViewClient.InjectionMode.ON_PAGE_START_ONLY);
            } else {
                Log.w(TAG, "CustomWebViewClient未设置，无法启用无拦截模式");
            }
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void setTimeout(int i, int i2, int i3) {
        try {
            this.connectTimeout = Math.max(1, i);
            this.readTimeout = Math.max(5, i2);
            this.writeTimeout = Math.max(5, i3);
            recreateHttpClient();
        } catch (Exception unused) {
        }
    }

    @JavascriptInterface
    public void setUrlSpecificTimeout(String str, int i) {
    }

    @JavascriptInterface
    public String testConnection() throws JSONException {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("status", "connected");
            jSONObject.put("timestamp", System.currentTimeMillis());
            jSONObject.put("version", "1.0.0");
            return jSONObject.toString();
        } catch (JSONException unused) {
            return "{\"status\":\"error\",\"message\":\"构建响应失败\"}";
        }
    }

    @JavascriptInterface
    public void updateConfig(String str) {
        try {
            JSONObject jSONObject = new JSONObject(str);
            jSONObject.toString();
            if (jSONObject.has("connectTimeout")) {
                this.connectTimeout = jSONObject.getInt("connectTimeout");
            }
            if (jSONObject.has("readTimeout")) {
                this.readTimeout = jSONObject.getInt("readTimeout");
            }
            if (jSONObject.has("writeTimeout")) {
                this.writeTimeout = jSONObject.getInt("writeTimeout");
            }
            if (jSONObject.has("connectTimeout") || jSONObject.has("readTimeout") || jSONObject.has("writeTimeout")) {
                recreateHttpClient();
            }
        } catch (Exception unused) {
        }
    }
}
