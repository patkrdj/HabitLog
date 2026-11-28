package com.example.habitlog;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.AtomicFile;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * HabitLog 시제품을 담은 화면 하나짜리 앱.
 *
 * 화면은 assets/index.html(프로토타입 페이지의 앱 모드)이 그린다.
 * 이 액티비티는 페이지가 혼자 할 수 없는 일만 맡는다:
 * 기기 햅틱, 시스템 막대 색, 뒤로 가기, 바깥 링크 열기, 그리고 기록 보관.
 *
 * 기록 보관: 페이지가 넘겨준 기록(JSON)을 앱 전용 폴더의 habitlog-data.json에 쓴다.
 * 이 폴더는 앱을 업데이트해도 지워지지 않고, 안드로이드 자동 백업에도 들어간다.
 * 쓸 때마다 바로 앞 내용을 habitlog-data.prev.json으로 한 벌 남긴다.
 * 백업 내보내기와 불러오기는 안드로이드 파일 선택 화면으로 사용자가 고른 곳에 쓰고 읽는다.
 */
public class MainActivity extends Activity {
    private static final String TAG = "HabitLog";
    private static final String START_URL = "file:///android_asset/index.html";
    private static final String DATA_FILE = "habitlog-data.json";
    private static final int REQ_EXPORT = 41;
    private static final int REQ_IMPORT = 42;
    private static final int MAX_IMPORT_BYTES = 8 * 1024 * 1024;
    private static final Object DATA_LOCK = new Object();

    /** 파일 선택 화면에서 저장할 곳을 고르는 동안 기다리는 백업 내용 */
    private String pendingExport;

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#F7F9FB"));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("file".equals(uri.getScheme())) {
                    return false;
                }
                openExternal(uri);
                return true;
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                Log.d(TAG, message.messageLevel() + " " + message.message() + " (line " + message.lineNumber() + ")");
                return true;
            }
        });
        webView.addJavascriptInterface(new NativeBridge(), "HabitLogNative");

        setContentView(webView);
        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(START_URL);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        webView.onResume();
    }

    @Override
    protected void onPause() {
        webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        webView.destroy();
        super.onDestroy();
    }

    private File dataFile(String name) {
        return new File(getFilesDir(), name);
    }

    private static byte[] readAll(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > limit) {
                throw new IOException("too large");
            }
        }
        return out.toByteArray();
    }

    /** AtomicFile로 쓴다. 쓰는 도중 앱이 꺼져도 이전 내용이 남는다. */
    private boolean writeAtomic(File file, String text) {
        AtomicFile atomic = new AtomicFile(file);
        FileOutputStream out = null;
        try {
            out = atomic.startWrite();
            out.write(text.getBytes(StandardCharsets.UTF_8));
            atomic.finishWrite(out);
            return true;
        } catch (IOException e) {
            if (out != null) {
                atomic.failWrite(out);
            }
            Log.e(TAG, "Could not write " + file.getName(), e);
            return false;
        }
    }

    private void tellPage(String script) {
        runOnUiThread(() -> webView.evaluateJavascript(script, null));
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Uri uri = (resultCode == RESULT_OK && data != null) ? data.getData() : null;
        if (requestCode == REQ_EXPORT) {
            String text = pendingExport;
            pendingExport = null;
            if (uri == null || text == null) {
                return;
            }
            boolean ok = false;
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                if (out != null) {
                    out.write(text.getBytes(StandardCharsets.UTF_8));
                    ok = true;
                }
            } catch (IOException | IllegalArgumentException | SecurityException e) {
                Log.e(TAG, "Export failed", e);
            }
            tellPage("window.habitlogDataMsg && window.habitlogDataMsg('" + (ok ? "exported" : "export-failed") + "')");
        } else if (requestCode == REQ_IMPORT) {
            if (uri == null) {
                return;
            }
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    throw new IOException("no stream");
                }
                String text = new String(readAll(in, MAX_IMPORT_BYTES), StandardCharsets.UTF_8);
                tellPage("window.habitlogImport && window.habitlogImport(" + JSONObject.quote(text) + ")");
            } catch (IOException | IllegalArgumentException | SecurityException e) {
                Log.e(TAG, "Import failed", e);
                tellPage("window.habitlogDataMsg && window.habitlogDataMsg('import-failed')");
            }
        }
    }

    /** 편집, 저녁 기록, 다른 탭은 페이지가 닫고 오늘로 돌아온다. 오늘 화면이면 앱을 닫는다. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        webView.evaluateJavascript(
                "(window.habitlogBack && window.habitlogBack()) ? 'handled' : 'exit'",
                value -> {
                    if (value == null || !value.contains("handled")) {
                        exitApp();
                    }
                });
    }

    @SuppressWarnings("deprecation")
    private void exitApp() {
        super.onBackPressed();
    }

    private void openExternal(Uri uri) {
        String scheme = uri.getScheme();
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "No app can open " + uri);
        }
    }

    /** 페이지의 햅틱 이름을 안드로이드 햅틱으로 옮긴다. 기기의 '터치 진동' 설정을 따른다. */
    private static int hapticFor(String kind) {
        if (kind == null) {
            return HapticFeedbackConstants.CLOCK_TICK;
        }
        switch (kind) {
            case "success":
                return Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS;
            case "heavy":
                return HapticFeedbackConstants.LONG_PRESS;
            case "rigid":
                return HapticFeedbackConstants.CONTEXT_CLICK;
            case "light":
                return HapticFeedbackConstants.KEYBOARD_TAP;
            case "selection":
                return Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.SEGMENT_TICK : HapticFeedbackConstants.CLOCK_TICK;
            case "soft":
            default:
                return HapticFeedbackConstants.CLOCK_TICK;
        }
    }

    @SuppressWarnings("deprecation")
    private void applyBars(String statusHex, String navHex, boolean darkBars) {
        try {
            Window window = getWindow();
            window.setStatusBarColor(Color.parseColor(statusHex));
            window.setNavigationBarColor(Color.parseColor(navHex));
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(darkBars ? 0 : light, light);
                }
            } else {
                View decor = window.getDecorView();
                int flags = decor.getSystemUiVisibility();
                flags = darkBars ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                if (Build.VERSION.SDK_INT >= 26) {
                    flags = darkBars ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
                }
                decor.setSystemUiVisibility(flags);
            }
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "Bad bar color " + statusHex + " / " + navHex);
        }
    }

    /** 페이지에서 window.HabitLogNative 로 부른다. */
    private final class NativeBridge {
        @JavascriptInterface
        public void haptic(final String kind) {
            runOnUiThread(() -> webView.performHapticFeedback(hapticFor(kind)));
        }

        @JavascriptInterface
        public void setBars(final String statusHex, final String navHex, final boolean darkBars) {
            runOnUiThread(() -> applyBars(statusHex, navHex, darkBars));
        }

        /** 저장된 기록. 아직 없으면 빈 문자열 */
        @JavascriptInterface
        public String loadData() {
            synchronized (DATA_LOCK) {
                File file = dataFile(DATA_FILE);
                if (!file.exists() && !new File(file.getPath() + ".bak").exists()) {
                    return "";
                }
                try {
                    return new String(new AtomicFile(file).readFully(), StandardCharsets.UTF_8);
                } catch (IOException e) {
                    Log.e(TAG, "Could not read data", e);
                    return "";
                }
            }
        }

        /** 기록 전체를 쓴다. 바로 앞 내용은 habitlog-data.prev.json으로 남긴다. */
        @JavascriptInterface
        public boolean saveData(String text) {
            if (text == null || text.isEmpty()) {
                return false;
            }
            synchronized (DATA_LOCK) {
                File file = dataFile(DATA_FILE);
                if (file.exists()) {
                    try {
                        byte[] prev = new AtomicFile(file).readFully();
                        if (new String(prev, StandardCharsets.UTF_8).equals(text)) {
                            return true;
                        }
                        writeAtomic(dataFile("habitlog-data.prev.json"), new String(prev, StandardCharsets.UTF_8));
                    } catch (IOException e) {
                        Log.w(TAG, "Could not keep previous data", e);
                    }
                }
                return writeAtomic(file, text);
            }
        }

        /** 기록을 따로 한 벌 남긴다(백업 불러오기 전, 읽을 수 없는 기록). 이름에는 영문, 숫자, - 만 쓴다. */
        @JavascriptInterface
        public boolean keepCopy(String tag, String text) {
            if (tag == null || text == null) {
                return false;
            }
            String safe = tag.replaceAll("[^a-zA-Z0-9-]", "");
            if (safe.isEmpty()) {
                return false;
            }
            synchronized (DATA_LOCK) {
                return writeAtomic(dataFile("habitlog-data." + safe + ".json"), text);
            }
        }

        /** 저장할 곳을 사용자가 고르게 하고, 고른 파일에 백업 내용을 쓴다. */
        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void exportData(final String fileName, final String text) {
            runOnUiThread(() -> {
                pendingExport = text;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                intent.putExtra(Intent.EXTRA_TITLE, fileName);
                try {
                    startActivityForResult(intent, REQ_EXPORT);
                } catch (ActivityNotFoundException e) {
                    pendingExport = null;
                    webView.evaluateJavascript("window.habitlogDataMsg && window.habitlogDataMsg('export-failed')", null);
                }
            });
        }

        /** 백업 파일을 사용자가 고르게 하고, 읽은 내용을 페이지에 넘긴다. */
        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void importData() {
            runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"application/json", "text/plain", "application/octet-stream"});
                try {
                    startActivityForResult(intent, REQ_IMPORT);
                } catch (ActivityNotFoundException e) {
                    webView.evaluateJavascript("window.habitlogDataMsg && window.habitlogDataMsg('import-failed')", null);
                }
            });
        }
    }
}
