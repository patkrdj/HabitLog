package com.example.habitlog;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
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

/**
 * HabitLog 시제품을 담은 화면 하나짜리 앱.
 *
 * 화면은 assets/index.html(프로토타입 페이지의 앱 모드)이 그린다.
 * 이 액티비티는 페이지가 혼자 할 수 없는 일만 맡는다:
 * 기기 햅틱, 시스템 막대 색, 뒤로 가기, 바깥 링크 열기.
 */
public class MainActivity extends Activity {
    private static final String TAG = "HabitLog";
    private static final String START_URL = "file:///android_asset/index.html";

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
    }
}
