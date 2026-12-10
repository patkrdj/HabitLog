package com.example.habitlog;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;

/**
 * HabitLog 시제품을 담은 화면 하나짜리 앱.
 *
 * 화면은 assets/index.html(프로토타입 페이지의 앱 모드)이 그린다.
 * 이 액티비티는 페이지가 혼자 할 수 없는 일만 맡는다:
 * 기기 햅틱, 시스템 막대 색, 뒤로 가기, 바깥 링크 열기, 그리고 기록 보관.
 *
 * 기록 보관: 페이지가 넘겨준 기록(JSON)을 HabitStore가 앱 전용 폴더의 파일에 쓴다.
 * 홈 화면 위젯(HabitWidget)도 같은 파일을 쓰므로, 위젯이 기록을 바꾸면 페이지에 다시 읽으라고 알리고
 * 페이지가 기록을 바꾸면 위젯을 다시 그린다.
 * 백업 내보내기와 불러오기는 안드로이드 파일 선택 화면으로 사용자가 고른 곳에 쓰고 읽는다.
 */
public class MainActivity extends Activity {
    private static final String TAG = "HabitLog";
    private static final String START_URL = "file:///android_asset/index.html";
    /** 화면 설정 몇 가지(지금은 페이지가 그려지기 전의 바탕색 하나). 기록이 아니라서 기록 파일과 따로 둔다 */
    private static final String UI_PREFS = "ui";
    private static final int REQ_EXPORT = 41;
    private static final int REQ_IMPORT = 42;
    private static final int MAX_IMPORT_BYTES = 8 * 1024 * 1024;
    private static final String RELOAD_SCRIPT = "window.habitlogReload && window.habitlogReload()";

    /** 지금 떠 있는 화면. 위젯이 기록을 바꿨을 때 페이지에 알리는 데 쓴다 */
    private static WeakReference<MainActivity> current = new WeakReference<>(null);

    /** 파일 선택 화면에서 저장할 곳을 고르는 동안 기다리는 백업 내용 */
    private String pendingExport;

    private WebView webView;

    /** 위젯처럼 앱 밖에서 기록을 바꿨을 때 부른다. 화면이 떠 있으면 페이지가 기록을 다시 읽는다. 메인 스레드에서 부른다. */
    static void dataChangedOutside() {
        MainActivity activity = current.get();
        if (activity != null && activity.webView != null && !activity.isFinishing()) {
            activity.webView.evaluateJavascript(RELOAD_SCRIPT, null);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        current = new WeakReference<>(this);

        // 페이지가 그려지기 전의 바탕색: 지난번 화면의 아래 막대 색을 쓴다. 어두운 테마를 고른 사람에게 밝은 바탕이 잠깐 비치지 않게
        int bg = getSharedPreferences(UI_PREFS, MODE_PRIVATE).getInt("bg", Color.parseColor("#F7F9FB"));
        getWindow().setBackgroundDrawable(new ColorDrawable(bg));
        webView = new WebView(this);
        webView.setBackgroundColor(bg);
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
        // 앱 밖에 있는 동안 위젯에서 체크했을 수 있으니 돌아올 때마다 기록을 다시 확인한다
        webView.evaluateJavascript(RELOAD_SCRIPT, null);
    }

    @Override
    protected void onPause() {
        webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (current.get() == this) {
            current = new WeakReference<>(null);
        }
        webView.destroy();
        super.onDestroy();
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
            int bg = Color.parseColor(navHex);
            webView.setBackgroundColor(bg);
            window.setBackgroundDrawable(new ColorDrawable(bg));
            getSharedPreferences(UI_PREFS, MODE_PRIVATE).edit().putInt("bg", bg).apply();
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
            return HabitStore.read(MainActivity.this);
        }

        /** "판번호:기록". 페이지는 이 판 번호를 들고 saveDataIf로 쓴다. */
        @JavascriptInterface
        public String loadDataRev() {
            return HabitStore.readWithRev(MainActivity.this);
        }

        /** 지금 파일의 판 번호. 페이지가 읽은 뒤에 위젯이 기록을 바꿨는지 볼 때 쓴다. */
        @JavascriptInterface
        public int dataRev() {
            return HabitStore.rev();
        }

        /**
         * 페이지가 읽은 판(baseRev) 그대로일 때만 기록 전체를 쓴다.
         * 새 판 번호, 또는 HabitStore.CONFLICT(그사이 위젯이 바꿈), HabitStore.FAILED를 돌려준다.
         * 기록이 바뀌었으면 위젯도 다시 그린다.
         */
        @JavascriptInterface
        public int saveDataIf(String text, int baseRev) {
            int result = HabitStore.writeIf(MainActivity.this, text, baseRev);
            if (result >= 0 && result != baseRev) {
                HabitWidget.refreshAll(getApplicationContext());
            }
            return result;
        }

        /** 기록을 따로 한 벌 남긴다(백업 불러오기 전, 읽을 수 없는 기록). */
        @JavascriptInterface
        public boolean keepCopy(String tag, String text) {
            return HabitStore.keepCopy(MainActivity.this, tag, text);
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
