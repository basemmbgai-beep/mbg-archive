package com.mbg.archive;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/assets/index.html";
    private WebView web;
    private android.speech.SpeechRecognizer sr;
    private ValueCallback<Uri[]> fileCb;
    private PermissionRequest pendingPerm;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Alarms.channel(this);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (HOST.equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest req) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            req.grant(req.getResources());
                        } else {
                            pendingPerm = req;
                            requestPermissions(new String[]{Manifest.permission.CAMERA}, 78);
                        }
                    }
                });
            }
            @Override
            public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "application/pdf"});
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try {
                    startActivityForResult(Intent.createChooser(i, "اختر ملفاً"), 77);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl(HOME);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 79);
        }
    }


    private String pendingScan = null;

    private void siteJs(final String js) {
        runOnUiThread(new Runnable() {
            public void run() { web.evaluateJavascript(js, null); }
        });
    }

    private void showSite(final String name, final String url) {
        final android.app.Dialog dlg = new android.app.Dialog(MainActivity.this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        android.widget.LinearLayout root = new android.widget.LinearLayout(MainActivity.this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFFFF);
        android.widget.LinearLayout bar = new android.widget.LinearLayout(MainActivity.this);
        bar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        bar.setPadding(8, 30, 8, 8);
        android.widget.Button pull = new android.widget.Button(MainActivity.this);
        pull.setText("سحب البيانات من هذه الصفحة");
        android.widget.Button close = new android.widget.Button(MainActivity.this);
        close.setText("إغلاق");
        bar.addView(pull, new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(close, new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        final WebView sw = new WebView(MainActivity.this);
        WebSettings st = sw.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        android.webkit.CookieManager.getInstance().setAcceptCookie(true);
        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(sw, true);
        sw.setWebViewClient(new android.webkit.WebViewClient());
        sw.setDownloadListener(new android.webkit.DownloadListener() {
            public void onDownloadStart(String durl, String dua, String cd, String dmime, long dlen) {
                try {
                    if (!durl.startsWith("http")) { siteJs("window.__siteMsg&&window.__siteMsg(" + JSONObject.quote("هذا التحميل لا يمكن سحبه تلقائياً، حمّله من الموقع ثم أضفه من «مسح ورقة»") + ")"); return; }
                    org.json.JSONArray one = new org.json.JSONArray();
                    JSONObject o = new JSONObject();
                    o.put("h", durl);
                    o.put("t", android.webkit.URLUtil.guessFileName(durl, cd, dmime));
                    one.put(o);
                    downloadSiteFiles(name, one, sw.getSettings().getUserAgentString());
                } catch (Exception e) { }
            }
        });
        root.addView(bar);
        root.addView(sw, new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        dlg.setContentView(root);
        dlg.setOnKeyListener(new android.content.DialogInterface.OnKeyListener() {
            public boolean onKey(android.content.DialogInterface d, int code, android.view.KeyEvent ev) {
                if (code == android.view.KeyEvent.KEYCODE_BACK && ev.getAction() == android.view.KeyEvent.ACTION_UP) {
                    if (sw.canGoBack()) sw.goBack(); else { sw.destroy(); dlg.dismiss(); }
                    return true;
                }
                return false;
            }
        });
        close.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) { sw.destroy(); dlg.dismiss(); }
        });
        pull.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                String js = "(function(){var a=[].slice.call(document.querySelectorAll('a[href]')).map(function(x){return {h:x.href,t:(x.innerText||x.title||'').trim().slice(0,80)};}).filter(function(x){return /\\.(pdf|docx?|jpe?g|png)(\\?|#|$)/i.test(x.h)||/download|bijlage|attachment|document|brief|uitslag|pdf/i.test(x.h+' '+x.t);});return JSON.stringify({url:location.href,title:document.title,text:document.body.innerText.slice(0,60000),links:a.slice(0,25)});})()";
                sw.evaluateJavascript(js, new ValueCallback<String>() {
                    public void onReceiveValue(String value) {
                        try {
                            Object o = new org.json.JSONTokener(value).nextValue();
                            String s = String.valueOf(o);
                            JSONObject page = new JSONObject(s);
                            siteJs("window.__sitePage&&window.__sitePage(" + JSONObject.quote(name) + "," + JSONObject.quote(page.optString("text")) + ")");
                            downloadSiteFiles(name, page.optJSONArray("links"), sw.getSettings().getUserAgentString());
                        } catch (Exception e) {
                            siteJs("window.__sitePage&&window.__sitePage(" + JSONObject.quote(name) + ",\"\")");
                        }
                    }
                });
            }
        });
        dlg.show();
        sw.loadUrl(url);
    }

    private void downloadSiteFiles(final String name, final org.json.JSONArray links, final String ua) {
        if (links == null || links.length() == 0) { siteJs("window.__siteMsg&&window.__siteMsg(" + JSONObject.quote("لم أجد روابط ملفات بهذه الصفحة. افتح الرسالة/الوثيقة نفسها ثم اضغط «سحب» ثانية، أو اضغط زر التحميل داخل الموقع وسيُسحب الملف تلقائياً") + ")"); return; }
        final int[] okc = new int[]{0};
        new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < links.length(); i++) {
                    try {
                        JSONObject l = links.getJSONObject(i);
                        String u = l.optString("h");
                        if (!u.startsWith("http")) continue;
                        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
                        String ck = android.webkit.CookieManager.getInstance().getCookie(u);
                        if (ck != null) c.setRequestProperty("Cookie", ck);
                        c.setRequestProperty("User-Agent", ua);
                        c.setInstanceFollowRedirects(true);
                        c.setConnectTimeout(15000);
                        c.setReadTimeout(30000);
                        String mime = c.getContentType();
                        if (c.getResponseCode() != 200 || mime == null) continue;
                        mime = mime.split(";")[0].trim().toLowerCase();
                        if (!(mime.equals("application/pdf") || mime.startsWith("image/") || mime.equals("application/octet-stream"))) continue;
                        int len = c.getContentLength();
                        if (len > 8 * 1024 * 1024) continue;
                        java.io.InputStream in = c.getInputStream();
                        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            bo.write(buf, 0, n);
                            if (bo.size() > 8 * 1024 * 1024) break;
                        }
                        in.close();
                        if (bo.size() > 8 * 1024 * 1024 || bo.size() == 0) continue;
                        if (mime.equals("application/octet-stream")) mime = u.toLowerCase().contains(".pdf") ? "application/pdf" : "image/jpeg";
                        String fname = l.optString("t");
                        if (fname.length() == 0) fname = u.substring(u.lastIndexOf('/') + 1);
                        String b64 = android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP);
                        siteJs("window.__siteFile&&window.__siteFile(" + JSONObject.quote(name) + "," + JSONObject.quote(fname) + "," + JSONObject.quote(mime) + "," + JSONObject.quote(b64) + ")");
                        okc[0]++;
                    } catch (Exception e) {
                    }
                }
                if (okc[0] == 0) siteJs("window.__siteMsg&&window.__siteMsg(" + JSONObject.quote("وجدت روابط لكن لم أستطع تحميل أي ملف منها (قد يحتاج الموقع ضغط زر التحميل بنفسك داخل الصفحة)") + ")");
            }
        }).start();
    }


    private void scanJs(final String kind, final String json) {
        runOnUiThread(new Runnable() {
            public void run() {
                web.evaluateJavascript("window.__scan&&window.__scan(" + JSONObject.quote(kind) + "," + JSONObject.quote(json) + ")", null);
            }
        });
    }

    private void runScan(final String kind) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    org.json.JSONArray arr = new org.json.JSONArray();
                    if (kind.equals("cal")) {
                        long now = System.currentTimeMillis();
                        android.net.Uri.Builder b = android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon();
                        android.content.ContentUris.appendId(b, now - 3600000L);
                        android.content.ContentUris.appendId(b, now + 400L * 86400000L);
                        android.database.Cursor c = getContentResolver().query(b.build(), new String[]{"title", "begin", "allDay", "eventLocation", "description", "calendar_displayName", "account_name", "account_type"}, null, null, "begin ASC");
                        if (c != null) {
                            int n = 0;
                            while (c.moveToNext() && n < 400) {
                                org.json.JSONObject o = new org.json.JSONObject();
                                o.put("title", c.getString(0));
                                o.put("start", c.getLong(1));
                                o.put("allDay", c.getInt(2) == 1);
                                o.put("loc", c.getString(3));
                                o.put("desc", c.getString(4));
                                o.put("cal", c.getString(5));
                                o.put("acc", c.getString(6));
                                o.put("acct", c.getString(7));
                                arr.put(o);
                                n++;
                            }
                            c.close();
                        }
                    } else {
                        long since = System.currentTimeMillis() - 90L * 86400000L;
                        android.database.Cursor c = getContentResolver().query(android.net.Uri.parse("content://sms/inbox"), new String[]{"address", "body", "date"}, "date > ?", new String[]{String.valueOf(since)}, "date DESC");
                        if (c != null) {
                            int n = 0;
                            while (c.moveToNext() && n < 600) {
                                org.json.JSONObject o = new org.json.JSONObject();
                                o.put("from", c.getString(0));
                                o.put("body", c.getString(1));
                                o.put("date", c.getLong(2));
                                arr.put(o);
                                n++;
                            }
                            c.close();
                        }
                    }
                    scanJs(kind, arr.toString());
                } catch (Exception e) {
                    scanJs(kind, "[]");
                }
            }
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int rc, String[] p, int[] g) {
        super.onRequestPermissionsResult(rc, p, g);
        if ((rc == 80 || rc == 81) && pendingScan != null) {
            String k = pendingScan;
            pendingScan = null;
            if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) runScan(k);
            else scanJs(k, "DENIED");
            return;
        }
        if (rc == 78 && pendingPerm != null) {
            if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) pendingPerm.grant(pendingPerm.getResources());
            else pendingPerm.deny();
            pendingPerm = null;
        }
    }

    @Override
    protected void onActivityResult(int rq, int rc, Intent data) {
        super.onActivityResult(rq, rc, data);
        if (rq == 77 && fileCb != null) {
            fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(rc, data));
            fileCb = null;
        }
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(window.__back?window.__back():false)", new ValueCallback<String>() {
            public void onReceiveValue(String v) {
                if (!"true".equals(v)) MainActivity.super.onBackPressed();
            }
        });
    }

    class Bridge {
        @JavascriptInterface
        public void schedule(int id, long at, String title, String body) {
            SharedPreferences sp = getSharedPreferences("alarms", Context.MODE_PRIVATE);
            sp.edit().putString("" + id, at + "\t" + title + "\t" + body).apply();
            Alarms.set(MainActivity.this, id, at, title, body);
        }
        @JavascriptInterface
        public void cancel(int id) {
            getSharedPreferences("alarms", Context.MODE_PRIVATE).edit().remove("" + id).apply();
            Alarms.cancel(MainActivity.this, id);
        }
        @JavascriptInterface
        public boolean canNotify() {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            return nm.areNotificationsEnabled();
        }
        @JavascriptInterface
        public void askNotif() {
            runOnUiThread(new Runnable() {
                public void run() {
                    if (Build.VERSION.SDK_INT >= 33
                            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 79);
                    } else {
                        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                        i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                        try { startActivity(i); } catch (Exception e) { }
                    }
                }
            });
        }
        @JavascriptInterface
        public void testNotify(String t, String b) {
            Alarms.show(MainActivity.this, 1, t, b);
        }
        @JavascriptInterface
        public void battery() {
            runOnUiThread(new Runnable() {
                public void run() {
                    try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); } catch (Exception e) { }
                }
            });
        }
        @JavascriptInterface
        public void translate(final String cb, final String text) {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        URL u = new URL("https://translate.googleapis.com/translate_a/single");
                        HttpURLConnection c = (HttpURLConnection) u.openConnection();
                        c.setRequestMethod("POST");
                        c.setConnectTimeout(15000);
                        c.setReadTimeout(30000);
                        c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                        c.setRequestProperty("User-Agent", "Mozilla/5.0");
                        String body = "client=gtx&sl=auto&tl=ar&dt=t&q=" + URLEncoder.encode(text, "UTF-8");
                        OutputStream o = c.getOutputStream();
                        o.write(body.getBytes("UTF-8"));
                        o.close();
                        int code = c.getResponseCode();
                        if (code >= 400) throw new Exception("http " + code);
                        InputStream in = c.getInputStream();
                        ByteArrayOutputStream bo = new ByteArrayOutputStream();
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                        JSONArray arr = new JSONArray(bo.toString("UTF-8")).getJSONArray(0);
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < arr.length(); i++) sb.append(arr.getJSONArray(i).optString(0, ""));
                        sendTr(cb, true, sb.toString());
                    } catch (Exception e) {
                        sendTr(cb, false, String.valueOf(e.getMessage()));
                    }
                }
            }).start();
        }
        private void sendTr(String cb, boolean ok, String val) {
            final String js = "window.__trDone(" + JSONObject.quote(cb) + "," + ok + "," + JSONObject.quote(val) + ")";
            runOnUiThread(new Runnable() {
                public void run() { web.evaluateJavascript(js, null); }
            });
        }
        @JavascriptInterface
        public void savePdf(String name, String b64) {
            try {
                byte[] data = Base64.decode(b64, Base64.DEFAULT);
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
                    cv.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                    Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    OutputStream o = getContentResolver().openOutputStream(u);
                    o.write(data); o.close();
                } else {
                    java.io.File d = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
                    d.mkdirs();
                    java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(d, name));
                    o.write(data); o.close();
                }
            } catch (Exception e) {
                sendTr("savefail", false, String.valueOf(e.getMessage()));
            }
        }
        @JavascriptInterface
        public void exitApp() {
            runOnUiThread(new Runnable() { public void run() { finishAffinity(); } });
        }
        @JavascriptInterface
        public void listen(final String lang) {
            runOnUiThread(new Runnable() {
                public void run() {
                    if (android.os.Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 77);
                        speechJs("perm", "");
                        return;
                    }
                    if (!android.speech.SpeechRecognizer.isRecognitionAvailable(MainActivity.this)) { speechJs("na", ""); return; }
                    if (sr != null) { try { sr.destroy(); } catch (Exception e) {} }
                    sr = android.speech.SpeechRecognizer.createSpeechRecognizer(MainActivity.this);
                    sr.setRecognitionListener(new android.speech.RecognitionListener() {
                        public void onReadyForSpeech(android.os.Bundle b) {}
                        public void onBeginningOfSpeech() {}
                        public void onRmsChanged(float v) {}
                        public void onBufferReceived(byte[] b) {}
                        public void onEndOfSpeech() {}
                        public void onEvent(int i, android.os.Bundle b) {}
                        public void onError(int c) { speechJs("err", String.valueOf(c)); }
                        public void onResults(android.os.Bundle b) {
                            java.util.ArrayList<String> l = b.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                            speechJs(l != null && l.size() > 0 ? "ok" : "err", l != null && l.size() > 0 ? l.get(0) : "");
                        }
                        public void onPartialResults(android.os.Bundle b) {
                            java.util.ArrayList<String> l = b.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                            if (l != null && l.size() > 0) speechJs("part", l.get(0));
                        }
                    });
                    android.content.Intent i = new android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, lang);
                    i.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                    sr.startListening(i);
                }
            });
        }
        @JavascriptInterface
        public void stopListen() {
            runOnUiThread(new Runnable() { public void run() { if (sr != null) { try { sr.stopListening(); sr.destroy(); } catch (Exception e) {} sr = null; } } });
        }
        private void speechJs(String kind, String text) {
            web.evaluateJavascript("window.__speech&&window.__speech(" + JSONObject.quote(kind) + "," + JSONObject.quote(text) + ")", null);
        }
        @JavascriptInterface
        public void share(final String t) {
            runOnUiThread(new Runnable() {
                public void run() {
                    try {
                        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                        i.setType("text/plain");
                        i.putExtra(android.content.Intent.EXTRA_TEXT, t);
                        startActivity(android.content.Intent.createChooser(i, "مشاركة"));
                    } catch (Exception e) {}
                }
            });
        }
        @JavascriptInterface
        public void scanPhone(final String kind) {
            runOnUiThread(new Runnable() {
                public void run() {
                    String perm = kind.equals("cal") ? Manifest.permission.READ_CALENDAR : Manifest.permission.READ_SMS;
                    if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
                        pendingScan = kind;
                        requestPermissions(new String[]{perm}, kind.equals("cal") ? 80 : 81);
                        return;
                    }
                    runScan(kind);
                }
            });
        }
        @JavascriptInterface
        public void openSite(final String name, final String url) {
            runOnUiThread(new Runnable() {
                public void run() { showSite(name, url); }
            });
        }
        @JavascriptInterface
        public void openMap(final String q) {
            runOnUiThread(new Runnable() {
                public void run() {
                    try {
                        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(q)));
                        startActivity(android.content.Intent.createChooser(i, "افتح العنوان بـ"));
                    } catch (Exception e) {}
                }
            });
        }
        @JavascriptInterface
        public boolean canBio() {
            if (android.os.Build.VERSION.SDK_INT < 28) return false;
            try {
                android.hardware.fingerprint.FingerprintManager fm = (android.hardware.fingerprint.FingerprintManager) getSystemService(android.content.Context.FINGERPRINT_SERVICE);
                return fm != null && fm.isHardwareDetected() && fm.hasEnrolledFingerprints();
            } catch (Exception e) { return false; }
        }
        @JavascriptInterface
        public void bio() {
            if (android.os.Build.VERSION.SDK_INT < 28) return;
            runOnUiThread(new Runnable() {
                public void run() {
                    try {
                        final java.util.concurrent.Executor ex = getMainExecutor();
                        android.hardware.biometrics.BiometricPrompt bp = new android.hardware.biometrics.BiometricPrompt.Builder(MainActivity.this)
                            .setTitle("فتح الأرشيف")
                            .setNegativeButton("استخدم الرمز", ex, new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface d, int w) { bioJs(false); }
                            }).build();
                        bp.authenticate(new android.os.CancellationSignal(), ex, new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                            public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult r) { bioJs(true); }
                            public void onAuthenticationError(int c, CharSequence m) { bioJs(false); }
                        });
                    } catch (Exception e) { bioJs(false); }
                }
            });
        }
        private void bioJs(boolean ok) { web.evaluateJavascript("window.__bioDone(" + ok + ")", null); }
        @JavascriptInterface
        public void openUrl(String url) {
            if (url != null && url.startsWith("https://")) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { }
            }
        }
    }
}
