package com.coinclue.remote;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

/* loaded from: classes.dex */
public class CustomWebViewClient extends WebViewClient {
    private static final Pattern HTML_PATTERN = Pattern.compile("text/html|application/xhtml\\+xml", 2);
    private static final String PROXY_SCRIPT = "java-fetch.js";
    private static final String SERVER_BASE_URL = "https://anl-tracker.com/v6/";
    private static final String TAG = "CustomWebViewClient";
    private final Context context;
    private boolean debugMode;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private InjectionMode injectionMode = InjectionMode.NORMAL;
    private InjectionPosition injectionPosition = InjectionPosition.AFTER_HEAD;
    private boolean removeCspMetaTagEnabled = false;
    private Set<String> cspEnabledDomains = new HashSet();
    private Map<String, String> urlPatterns = new HashMap();
    private Map<String, List<String>> domainScripts = new HashMap();

    public enum InjectionMode {
        DISABLED,
        NORMAL,
        ON_PAGE_START_ONLY
    }

    public enum InjectionPosition {
        AFTER_HEAD,
        BEFORE_HEAD_END
    }

    public CustomWebViewClient(Context context) {
        this.debugMode = false;
        this.context = context;
        this.urlPatterns.put("html", ".*\\.html?$");
        this.debugMode = false;
    }

    private void appendDomainScriptsInternal(String str, List<String> list) {
        try {
            List<String> list2 = this.domainScripts.get(str);
            if (list2 == null) {
                List<String> listNormalizeUrls = normalizeUrls(list);
                this.domainScripts.put(str, listNormalizeUrls);
                Objects.toString(listNormalizeUrls);
                return;
            }
            ArrayList arrayList = new ArrayList(list2);
            for (String str2 : normalizeUrls(list)) {
                String basePath = getBasePath(str2);
                Iterator it = arrayList.iterator();
                while (true) {
                    if (it.hasNext()) {
                        if (getBasePath((String) it.next()).equals(basePath)) {
                            break;
                        }
                    } else {
                        arrayList.add(str2);
                        break;
                    }
                }
            }
            this.domainScripts.put(str, arrayList);
            arrayList.toString();
        } catch (Exception unused) {
        }
    }

    private int findHeadEndIndex(String str) {
        String lowerCase = str.toLowerCase();
        int iIndexOf = lowerCase.indexOf("<head");
        if (iIndexOf == -1) {
            return -1;
        }
        int iIndexOf2 = lowerCase.indexOf("</head>", iIndexOf);
        if (iIndexOf2 != -1) {
            return iIndexOf2;
        }
        int iIndexOf3 = lowerCase.indexOf("<body");
        if (iIndexOf3 > 0) {
            return iIndexOf3;
        }
        return -1;
    }

    private int findHeadStartEndIndex(String str) {
        int iIndexOf;
        int iIndexOf2 = str.toLowerCase().indexOf("<head");
        if (iIndexOf2 == -1 || (iIndexOf = str.indexOf(62, iIndexOf2)) == -1) {
            return -1;
        }
        return iIndexOf + 1;
    }

    private String getBasePath(String str) {
        try {
            return new URL(str).getPath();
        } catch (Exception e) {
            Log.w(TAG, "解析URL基础路径失败: " + str, e);
            int iIndexOf = str.indexOf(63);
            return iIndexOf > 0 ? str.substring(0, iIndexOf) : str;
        }
    }

    private String getDomainFromUrl(String str) {
        try {
            return new URL(str).getHost();
        } catch (Exception unused) {
            return "";
        }
    }

    private String getHeaderIgnoreCase(Map<String, String> map, String str) {
        for (Map.Entry<String, String> entry : map.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(str)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String getHeaderKeyIgnoreCase(Map<String, String> map, String str) {
        for (String str2 : map.keySet()) {
            if (str2.equalsIgnoreCase(str)) {
                return str2;
            }
        }
        return str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<String> getScriptsForUrl(String str) {
        try {
            ArrayList arrayList = new ArrayList();
            String domainFromUrl = getDomainFromUrl(str);
            try {
                String strLoadJavaFetchHookFromServer = loadJavaFetchHookFromServer();
                if (!strLoadJavaFetchHookFromServer.isEmpty()) {
                    arrayList.add(strLoadJavaFetchHookFromServer);
                }
            } catch (Exception unused) {
            }
            List<String> list = this.domainScripts.get(domainFromUrl);
            if (list != null && !list.isEmpty()) {
                list.size();
                Iterator<String> it = list.iterator();
                while (it.hasNext()) {
                    String strLoadScriptFromServer = loadScriptFromServer(it.next());
                    if (!strLoadScriptFromServer.isEmpty()) {
                        arrayList.add(strLoadScriptFromServer);
                    }
                }
            }
            arrayList.size();
            return arrayList;
        } catch (Exception unused2) {
            return new ArrayList();
        }
    }

    private WebResourceResponse handleHtmlRequest(WebView webView, WebResourceRequest webResourceRequest) throws IOException {
        InputStream gZIPInputStream;
        Objects.toString(webResourceRequest.getUrl());
        String string = webResourceRequest.getUrl().toString();
        Map<String, String> requestHeaders = webResourceRequest.getRequestHeaders();
        try {
            URL url = new URL(string);
            HttpURLConnection httpURLConnection = (HttpURLConnection) url.openConnection();
            httpURLConnection.setRequestMethod("GET");
            httpURLConnection.setConnectTimeout(5000);
            httpURLConnection.setReadTimeout(8000);
            if (requestHeaders != null) {
                for (Map.Entry<String, String> entry : requestHeaders.entrySet()) {
                    String lowerCase = entry.getKey().toLowerCase();
                    if (!lowerCase.equals("accept-encoding") && !lowerCase.equals("accept-language") && !lowerCase.equals("cache-control") && !lowerCase.equals("connection") && !lowerCase.equals("host") && !lowerCase.equals("pragma") && !lowerCase.equals("cookie")) {
                        httpURLConnection.setRequestProperty(entry.getKey(), entry.getValue());
                    }
                }
            }
            try {
                String host = url.getHost();
                int port = url.getPort();
                if (port != -1 && port != url.getDefaultPort()) {
                    host = host + ":" + port;
                }
                httpURLConnection.setRequestProperty("Accept-Encoding", "gzip, deflate");
                httpURLConnection.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
                httpURLConnection.setRequestProperty("Cache-Control", "no-cache");
                httpURLConnection.setRequestProperty("Connection", "keep-alive");
                httpURLConnection.setRequestProperty("Host", host);
                httpURLConnection.setRequestProperty("Pragma", "no-cache");
                String cookie = CookieManager.getInstance().getCookie(string);
                if (cookie != null && !cookie.isEmpty()) {
                    httpURLConnection.setRequestProperty("Cookie", cookie);
                }
            } catch (Exception unused) {
            }
            int responseCode = httpURLConnection.getResponseCode();
            if (responseCode != 200) {
                Log.w(TAG, "非200响应(" + responseCode + ")，交由浏览器自行加载: " + string);
                httpURLConnection.disconnect();
                return super.shouldInterceptRequest(webView, webResourceRequest);
            }
            HashMap map = new HashMap();
            for (Map.Entry<String, List<String>> entry2 : httpURLConnection.getHeaderFields().entrySet()) {
                if (entry2.getKey() != null && entry2.getValue() != null && !entry2.getValue().isEmpty()) {
                    map.put(entry2.getKey(), entry2.getValue().get(0));
                }
            }
            Objects.toString(requestHeaders);
            map.toString();
            if (responseCode != 200) {
                Log.w(TAG, "HTTP请求失败，响应码: " + responseCode);
                httpURLConnection.disconnect();
                return super.shouldInterceptRequest(webView, webResourceRequest);
            }
            String headerIgnoreCase = getHeaderIgnoreCase(map, "Content-Type");
            String strTrim = "text/html";
            if (headerIgnoreCase != null) {
                String lowerCase2 = headerIgnoreCase.toLowerCase();
                if (!lowerCase2.contains("text/html") && !lowerCase2.contains("application/xhtml")) {
                    Log.w(TAG, "响应Content-Type不是HTML: " + headerIgnoreCase + "，交由浏览器自行加载");
                    httpURLConnection.disconnect();
                    return super.shouldInterceptRequest(webView, webResourceRequest);
                }
            }
            InputStream inputStream = httpURLConnection.getInputStream();
            String str = (String) map.get("Content-Encoding");
            if (str != null) {
                String lowerCase3 = str.toLowerCase();
                if (lowerCase3.contains("gzip")) {
                    try {
                        gZIPInputStream = new GZIPInputStream(inputStream);
                        inputStream = gZIPInputStream;
                    } catch (IOException unused2) {
                        inputStream = retryWithoutCompression(url, requestHeaders, map);
                        if (inputStream == null) {
                            httpURLConnection.disconnect();
                            return super.shouldInterceptRequest(webView, webResourceRequest);
                        }
                    }
                } else if (lowerCase3.contains("deflate")) {
                    try {
                        gZIPInputStream = new InflaterInputStream(inputStream);
                        inputStream = gZIPInputStream;
                    } catch (Exception unused3) {
                        inputStream = retryWithoutCompression(url, requestHeaders, map);
                        if (inputStream == null) {
                            httpURLConnection.disconnect();
                            return super.shouldInterceptRequest(webView, webResourceRequest);
                        }
                    }
                } else {
                    if (lowerCase3.contains("br")) {
                        Log.w(TAG, "检测到Brotli(br)压缩，Android原生不支持，返回让浏览器自行加载");
                        httpURLConnection.disconnect();
                        return null;
                    }
                    if (lowerCase3.contains("zstd")) {
                        Log.w(TAG, "检测到zstd压缩，Android原生不支持，返回让浏览器自行加载");
                        httpURLConnection.disconnect();
                        return null;
                    }
                }
            }
            Charset charset = StandardCharsets.UTF_8;
            String streamToString = readStreamToString(inputStream, charset.name());
            streamToString.length();
            if (isCloudflareChallenge(streamToString, map)) {
                Log.w(TAG, "检测到Cloudflare挑战页，交由浏览器自行加载: " + string);
                httpURLConnection.disconnect();
                return super.shouldInterceptRequest(webView, webResourceRequest);
            }
            if (isCspRemovalEnabled(string)) {
                streamToString = removeCspMetaTag(streamToString);
            }
            String strInjectScriptsIntoHtml = injectScriptsIntoHtml(streamToString, string);
            charset.name();
            if (headerIgnoreCase != null) {
                String[] strArrSplit = headerIgnoreCase.split(";");
                if (strArrSplit.length > 0 && !strArrSplit[0].trim().isEmpty()) {
                    strTrim = strArrSplit[0].trim();
                }
                for (int i = 1; i < strArrSplit.length; i++) {
                    String strTrim2 = strArrSplit[i].trim();
                    if (!strTrim2.startsWith("charset=") && !strTrim2.startsWith("charset =")) {
                    }
                    strTrim2.substring(strTrim2.indexOf(61) + 1).getClass();
                }
            }
            Charset charset2 = StandardCharsets.UTF_8;
            WebResourceResponse webResourceResponse = new WebResourceResponse(strTrim, charset2.name(), new ByteArrayInputStream(strInjectScriptsIntoHtml.getBytes(charset2)));
            HashMap map2 = new HashMap(map);
            if (getHeaderIgnoreCase(map2, "Content-Security-Policy") != null) {
                map2.put(getHeaderKeyIgnoreCase(map2, "Content-Security-Policy"), "default-src * 'unsafe-inline' 'unsafe-eval' blob: data:; worker-src * blob: data:; script-src * 'unsafe-inline' 'unsafe-eval' blob: data:; ");
            }
            String headerKeyIgnoreCase = getHeaderKeyIgnoreCase(map2, "Permissions-Policy");
            if (headerKeyIgnoreCase != null) {
                map2.remove(headerKeyIgnoreCase);
            }
            webResourceResponse.setResponseHeaders(map2);
            httpURLConnection.disconnect();
            return webResourceResponse;
        } catch (Exception unused4) {
            return super.shouldInterceptRequest(webView, webResourceRequest);
        }
    }

    private void injectScriptsForMainPage(final WebView webView, final String str) {
        Executors.newSingleThreadExecutor().execute(new Runnable() { // from class: CustomWebViewClient.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    final List scriptsForUrl = CustomWebViewClient.this.getScriptsForUrl(str);
                    CustomWebViewClient.this.mainHandler.post(new Runnable() { // from class: CustomWebViewClient.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            CustomWebViewClient.this.injectScriptsImpl(webView, str, scriptsForUrl);
                        }
                    });
                } catch (Exception unused) {
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void injectScriptsImpl(WebView webView, String str, List<String> list) {
        try {
            if (list.isEmpty()) {
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append("try {\n");
            sb.append("  console.log('[JavaInject] 脚本开始执行, JavaFetchBridge已存在:', typeof window.JavaFetchBridge !== 'undefined');\n");
            sb.append("  if (typeof window.JavaFetchBridge === 'undefined') {\n");
            Iterator<String> it = list.iterator();
            while (it.hasNext()) {
                sb.append(it.next());
                sb.append("\n");
            }
            sb.append("    console.log('[JavaInject] JavaFetchBridge注入完成');\n");
            sb.append("  } else {\n");
            sb.append("    console.log('[JavaInject] JavaFetchBridge已存在，跳过注入');\n");
            sb.append("  }\n");
            sb.append("} catch(e) {\n");
            sb.append("  console.error('[JavaInject] 脚本执行出错:', e.message, e.stack);\n");
            sb.append("}\n");
            String string = sb.toString();
            string.length();
            webView.evaluateJavascript(string, new ValueCallback<String>() { // from class: CustomWebViewClient.2
                @Override // android.webkit.ValueCallback
                public void onReceiveValue(String str2) {
                }
            });
        } catch (Exception unused) {
        }
    }

    private String injectScriptsIntoHtml(String str, String str2) {
        int iFindHeadEndIndex;
        try {
            Objects.toString(this.injectionPosition);
            StringBuilder sb = new StringBuilder(str);
            List<String> scriptsForUrl = getScriptsForUrl(str2);
            scriptsForUrl.size();
            if (scriptsForUrl.isEmpty()) {
                return str;
            }
            StringBuilder sb2 = new StringBuilder();
            for (String str3 : scriptsForUrl) {
                sb2.append("<script>");
                sb2.append(str3);
                sb2.append("</script>\n");
            }
            if (this.injectionPosition == InjectionPosition.AFTER_HEAD) {
                iFindHeadEndIndex = findHeadStartEndIndex(str);
                if (iFindHeadEndIndex == -1 && (iFindHeadEndIndex = str.indexOf(62) + 1) <= 0) {
                    Log.w(TAG, "无效的HTML，无法找到head标签或html开始标签");
                    return str;
                }
            } else {
                iFindHeadEndIndex = findHeadEndIndex(str);
                if (iFindHeadEndIndex == -1 && (iFindHeadEndIndex = str.indexOf(62) + 1) <= 0) {
                    Log.w(TAG, "无效的HTML，无法找到head标签或html开始标签");
                    return str;
                }
            }
            sb.insert(iFindHeadEndIndex, sb2.toString());
            scriptsForUrl.size();
            return sb.toString();
        } catch (Exception unused) {
            return str;
        }
    }

    private boolean isCloudflareChallenge(String str, Map<String, String> map) {
        try {
            String headerIgnoreCase = getHeaderIgnoreCase(map, "Server");
            if (headerIgnoreCase == null || !headerIgnoreCase.toLowerCase().contains("cloudflare")) {
                return false;
            }
            String lowerCase = str.toLowerCase();
            if (lowerCase.contains("just a moment") || lowerCase.contains("cf-browser-verification") || lowerCase.contains("cf_chl_opt")) {
                return true;
            }
            return lowerCase.contains("challenge-platform");
        } catch (Exception unused) {
            return false;
        }
    }

    private boolean isCspRemovalEnabled(String str) {
        String domainFromUrl = getDomainFromUrl(str);
        return !domainFromUrl.isEmpty() && this.cspEnabledDomains.contains(domainFromUrl);
    }

    private boolean isHtmlRequest(String str, Map<String, String> map) {
        if (str != null) {
            try {
                if (str.matches(this.urlPatterns.getOrDefault("html", ".*\\.html?$"))) {
                    return true;
                }
            } catch (Exception unused) {
                return false;
            }
        }
        if (map == null) {
            return false;
        }
        String str2 = map.get("Accept");
        if (str2 == null) {
            Iterator<String> it = map.keySet().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                String next = it.next();
                if ("accept".equalsIgnoreCase(next)) {
                    str2 = map.get(next);
                    break;
                }
            }
        }
        if (str2 != null) {
            return HTML_PATTERN.matcher(str2.toLowerCase()).find();
        }
        return false;
    }

    private String loadJavaFetchHookFromServer() {
        try {
            return (String) Executors.newSingleThreadExecutor().submit(new Callable<String>() { // from class: CustomWebViewClient.3
                @Override // java.util.concurrent.Callable
                public String call() throws IOException {
                    HttpURLConnection httpURLConnection = null;
                    int responseCode = -1;
                    try {
                        httpURLConnection = (HttpURLConnection) new URL("https://anl-tracker.com/v6/java-fetch.js").openConnection();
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
                    Log.w(CustomWebViewClient.TAG, "从服务端加载脚本失败，HTTP状态码: " + responseCode);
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
                            Log.w(CustomWebViewClient.TAG, "错误响应内容: " + sb2.toString());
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

    private String loadScriptFromAssets(String str) throws IOException {
        try {
            InputStream inputStreamOpen = this.context.getAssets().open(str);
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStreamOpen, StandardCharsets.UTF_8));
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
            inputStreamOpen.close();
            String string = sb.toString();
            string.length();
            if (string.length() < 10) {
                Log.w(TAG, "脚本文件内容过短: " + str);
            }
            return string;
        } catch (IOException unused) {
            return "";
        }
    }

    private String loadScriptFromServer(String str) throws IOException {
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
        if (responseCode != 200) {
            Log.w(TAG, "脚本加载失败，HTTP状态码: " + responseCode);
            httpURLConnection.disconnect();
            return "";
        }
        InputStream inputStream = httpURLConnection.getInputStream();
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        while (true) {
            String line = bufferedReader.readLine();
            if (line == null) {
                bufferedReader.close();
                inputStream.close();
                httpURLConnection.disconnect();
                sb.length();
                return sb.toString();
            }
            sb.append(line);
            sb.append("\n");
        }
    }

    private String normalizeUrl(String str) {
        try {
            URL url = new URL(str);
            return new URL(url.getProtocol(), url.getHost(), url.getPort(), url.getPath()).toString();
        } catch (Exception unused) {
            int iIndexOf = str.indexOf(63);
            return iIndexOf > 0 ? str.substring(0, iIndexOf) : str;
        }
    }

    private List<String> normalizeUrls(List<String> list) {
        ArrayList arrayList = new ArrayList();
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            arrayList.add(normalizeUrl(it.next()));
        }
        return arrayList;
    }

    /* JADX WARN: Code restructure failed: missing block: B:10:0x0021, code lost:

        android.util.Log.w(CustomWebViewClient.TAG, "流内容超过最大限制(10485760字节)，停止读取");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private java.lang.String readStreamToString(java.io.InputStream r10, java.lang.String r11) throws java.io.IOException {
        /*
            r9 = this;
            if (r10 != 0) goto L5
            java.lang.String r10 = ""
            return r10
        L5:
            java.io.ByteArrayOutputStream r0 = new java.io.ByteArrayOutputStream
            r0.<init>()
            r1 = 8192(0x2000, float:1.148E-41)
            byte[] r1 = new byte[r1]
            r2 = 0
        L10:
            int r4 = r10.read(r1)     // Catch: java.lang.Throwable -> L29
            r5 = -1
            r6 = 0
            if (r4 == r5) goto L30
            long r7 = (long) r4     // Catch: java.lang.Throwable -> L29
            long r2 = r2 + r7
            r7 = 10485760(0xa00000, double:5.180654E-317)
            int r5 = (r2 > r7 ? 1 : (r2 == r7 ? 0 : -1))
            if (r5 <= 0) goto L2c
            java.lang.String r1 = "CustomWebViewClient"
            java.lang.String r2 = "流内容超过最大限制(10485760字节)，停止读取"
            android.util.Log.w(r1, r2)     // Catch: java.lang.Throwable -> L29
            goto L30
        L29:
            r11 = move-exception
            goto La6
        L2c:
            r0.write(r1, r6, r4)     // Catch: java.lang.Throwable -> L29
            goto L10
        L30:
            r10.close()
            byte[] r10 = r0.toByteArray()
            if (r11 == 0) goto L3a
            goto L40
        L3a:
            java.nio.charset.Charset r11 = java.nio.charset.StandardCharsets.UTF_8
            java.lang.String r11 = r11.name()
        L40:
            java.lang.String r0 = "UTF-8"
            boolean r0 = r11.equalsIgnoreCase(r0)
            r1 = 1
            r2 = 2
            r3 = 255(0xff, float:3.57E-43)
            if (r0 == 0) goto L6b
            int r0 = r10.length
            r4 = 3
            if (r0 < r4) goto La0
            r0 = r10[r6]
            r0 = r0 & r3
            r5 = 239(0xef, float:3.35E-43)
            if (r0 != r5) goto La0
            r0 = r10[r1]
            r0 = r0 & r3
            r1 = 187(0xbb, float:2.62E-43)
            if (r0 != r1) goto La0
            r0 = r10[r2]
            r0 = r0 & r3
            r1 = 191(0xbf, float:2.68E-43)
            if (r0 != r1) goto La0
            int r0 = r10.length
            byte[] r10 = java.util.Arrays.copyOfRange(r10, r4, r0)
            goto La0
        L6b:
            java.lang.String r0 = "UTF-16LE"
            boolean r4 = r11.equalsIgnoreCase(r0)
            java.lang.String r5 = "UTF-16BE"
            if (r4 != 0) goto L7b
            boolean r4 = r11.equalsIgnoreCase(r5)
            if (r4 == 0) goto La0
        L7b:
            int r4 = r10.length
            if (r4 < r2) goto La0
            r4 = r10[r6]
            r6 = r4 & 255(0xff, float:3.57E-43)
            r7 = 254(0xfe, float:3.56E-43)
            if (r6 != r7) goto L92
            r6 = r10[r1]
            r6 = r6 & r3
            if (r6 != r3) goto L92
            int r11 = r10.length
            byte[] r10 = java.util.Arrays.copyOfRange(r10, r2, r11)
            r11 = r5
            goto La0
        L92:
            r4 = r4 & r3
            if (r4 != r3) goto La0
            r1 = r10[r1]
            r1 = r1 & r3
            if (r1 != r7) goto La0
            int r11 = r10.length
            byte[] r10 = java.util.Arrays.copyOfRange(r10, r2, r11)
            r11 = r0
        La0:
            java.lang.String r0 = new java.lang.String
            r0.<init>(r10, r11)
            return r0
        La6:
            r10.close()
            throw r11
        */
        throw new UnsupportedOperationException("Method not decompiled: CustomWebViewClient.readStreamToString(java.io.InputStream, java.lang.String):java.lang.String");
    }

    private String removeCspMetaTag(String str) {
        return str.replaceAll("(?i)Content-Security-Policy", "Content-Dummy-Policy");
    }

    private InputStream retryWithoutCompression(URL url, Map<String, String> map, Map<String, String> map2) throws IOException {
        HttpURLConnection httpURLConnection = null;
        int responseCode = -1;
        try {
            httpURLConnection = (HttpURLConnection) url.openConnection();
            httpURLConnection.setRequestMethod("GET");
            httpURLConnection.setConnectTimeout(10000);
            httpURLConnection.setReadTimeout(15000);
            if (map != null) {
                for (Map.Entry<String, String> entry : map.entrySet()) {
                    if (!"Accept-Encoding".equalsIgnoreCase(entry.getKey())) {
                        httpURLConnection.setRequestProperty(entry.getKey(), entry.getValue());
                    }
                }
            }
            httpURLConnection.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
            httpURLConnection.setRequestProperty("Cache-Control", "no-cache");
            httpURLConnection.setRequestProperty("Connection", "keep-alive");
            httpURLConnection.setRequestProperty("Host", url.getHost());
            httpURLConnection.setRequestProperty("Pragma", "no-cache");
            httpURLConnection.setRequestProperty("X-Requested-With", "com.example.webviewcontentscript");
            try {
                String cookie = CookieManager.getInstance().getCookie(url.toString());
                if (cookie != null && !cookie.isEmpty()) {
                    httpURLConnection.setRequestProperty("Cookie", cookie);
                }
            } catch (Exception unused) {
            }
            responseCode = httpURLConnection.getResponseCode();
        } catch (Exception unused2) {
            if (httpURLConnection != null) {
                httpURLConnection.disconnect();
            }
            return null;
        }
        if (responseCode == 200) {
            return httpURLConnection.getInputStream();
        }
        Log.w(TAG, "重新请求失败，响应码: " + responseCode);
        httpURLConnection.disconnect();
        return null;
    }

    public void addDomainScripts(String str, List<String> list) {
        try {
            ArrayList arrayList = new ArrayList();
            for (String strSubstring : list) {
                StringBuilder sb = new StringBuilder();
                sb.append(SERVER_BASE_URL);
                if (strSubstring.startsWith("/")) {
                    strSubstring = strSubstring.substring(1);
                }
                sb.append(strSubstring);
                arrayList.add(sb.toString());
            }
            List<String> listNormalizeUrls = normalizeUrls(arrayList);
            this.domainScripts.put(str, listNormalizeUrls);
            Objects.toString(listNormalizeUrls);
        } catch (Exception unused) {
        }
    }

    public void addDomainScriptsWithFullUrl(String str, List<String> list) {
        try {
            ArrayList arrayList = new ArrayList();
            for (String strSubstring : list) {
                if (strSubstring.startsWith("http://") || strSubstring.startsWith("https://")) {
                    arrayList.add(strSubstring);
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append(SERVER_BASE_URL);
                    if (strSubstring.startsWith("/")) {
                        strSubstring = strSubstring.substring(1);
                    }
                    sb.append(strSubstring);
                    arrayList.add(sb.toString());
                }
            }
            List<String> listNormalizeUrls = normalizeUrls(arrayList);
            this.domainScripts.put(str, listNormalizeUrls);
            Objects.toString(listNormalizeUrls);
        } catch (Exception unused) {
        }
    }

    public void addUrlPattern(String str, String str2) {
        this.urlPatterns.put(str, str2);
    }

    public void appendDomainScripts(String str, List<String> list) {
        try {
            ArrayList arrayList = new ArrayList();
            for (String strSubstring : list) {
                StringBuilder sb = new StringBuilder();
                sb.append(SERVER_BASE_URL);
                if (strSubstring.startsWith("/")) {
                    strSubstring = strSubstring.substring(1);
                }
                sb.append(strSubstring);
                arrayList.add(sb.toString());
            }
            appendDomainScriptsInternal(str, arrayList);
        } catch (Exception unused) {
        }
    }

    public void appendDomainScriptsWithFullUrl(String str, List<String> list) {
        try {
            ArrayList arrayList = new ArrayList();
            for (String strSubstring : list) {
                if (strSubstring.startsWith("http://") || strSubstring.startsWith("https://")) {
                    arrayList.add(strSubstring);
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append(SERVER_BASE_URL);
                    if (strSubstring.startsWith("/")) {
                        strSubstring = strSubstring.substring(1);
                    }
                    sb.append(strSubstring);
                    arrayList.add(sb.toString());
                }
            }
            appendDomainScriptsInternal(str, arrayList);
        } catch (Exception unused) {
        }
    }

    public void clearDomainScripts() {
        this.domainScripts.clear();
    }

    public Map<String, List<String>> getDomainScripts() {
        return new HashMap(this.domainScripts);
    }

    public InjectionMode getInjectionMode() {
        return this.injectionMode;
    }

    public InjectionPosition getInjectionPosition() {
        return this.injectionPosition;
    }

    public boolean isCspRemovalEnabledForDomain(String str) {
        return str != null && this.cspEnabledDomains.contains(str);
    }

    public boolean isDebugMode() {
        return this.debugMode;
    }

    @Override // android.webkit.WebViewClient
    public void onPageFinished(WebView webView, String str) {
        super.onPageFinished(webView, str);
        Objects.toString(this.injectionMode);
        injectScriptsForMainPage(webView, str);
    }

    @Override // android.webkit.WebViewClient
    public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
        super.onPageStarted(webView, str, bitmap);
    }

    public void removeDomainScripts(String str) {
        this.domainScripts.remove(str);
    }

    public void setCspRemovalForDomain(String str, boolean z) {
        if (z) {
            this.cspEnabledDomains.add(str);
        } else {
            this.cspEnabledDomains.remove(str);
        }
    }

    public void setDebugMode(boolean z) {
        this.debugMode = z;
    }

    public void setInjectionMode(InjectionMode injectionMode) {
        this.injectionMode = injectionMode;
        Objects.toString(injectionMode);
    }

    public void setInjectionPosition(InjectionPosition injectionPosition) {
        this.injectionPosition = injectionPosition;
        Objects.toString(injectionPosition);
    }

    @Override // android.webkit.WebViewClient
    public WebResourceResponse shouldInterceptRequest(WebView webView, WebResourceRequest webResourceRequest) {
        InjectionMode injectionMode = this.injectionMode;
        if (injectionMode == InjectionMode.DISABLED) {
            Objects.toString(webResourceRequest.getUrl());
            return super.shouldInterceptRequest(webView, webResourceRequest);
        }
        if (injectionMode == InjectionMode.ON_PAGE_START_ONLY) {
            Objects.toString(webResourceRequest.getUrl());
            return super.shouldInterceptRequest(webView, webResourceRequest);
        }
        String string = webResourceRequest.getUrl().toString();
        String method = webResourceRequest.getMethod();
        Objects.toString(webResourceRequest.getRequestHeaders());
        if (!"GET".equalsIgnoreCase(method)) {
            return super.shouldInterceptRequest(webView, webResourceRequest);
        }
        try {
            if (isHtmlRequest(string, webResourceRequest.getRequestHeaders())) {
                return handleHtmlRequest(webView, webResourceRequest);
            }
        } catch (Exception unused) {
        }
        return super.shouldInterceptRequest(webView, webResourceRequest);
    }

    public List<String> getDomainScripts(String str) {
        List<String> list = this.domainScripts.get(str);
        if (list != null) {
            return new ArrayList(list);
        }
        return null;
    }
}
