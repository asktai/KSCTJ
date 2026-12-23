package com.asktai.ksctj;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * 极简 WebView 壳：直接加载线上 H5（竹小苗计算出题机）。
 * 网页改版并发布后，App 下次打开自动生效，无需重新打包。
 */
public class MainActivity extends Activity {

    private static final String START_URL = "https://zhuxiaomiao-quiz.app.workbuddy.host/?sharecode=56WSXVD45D";
    private static final String MAIN_HOST = "zhuxiaomiao-quiz.app.workbuddy.host";

    private WebView webView;
    private ProgressBar progress;
    private View splash;
    private LinearLayout errorBox;
    private TextView errorText;
    private boolean loadFailed = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        webView = findViewById(R.id.webview);
        progress = findViewById(R.id.progress);
        splash = findViewById(R.id.splash);
        errorBox = findViewById(R.id.errorBox);
        errorText = findViewById(R.id.errorText);
        Button retry = findViewById(R.id.retryBtn);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setTextZoom(100);

        webView.setBackgroundColor(0xFFF1F8E9);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.addJavascriptInterface(new Bridge(), "KSAndroidApp");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUrl(request.getUrl());
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                loadFailed = false;
                errorBox.setVisibility(View.GONE);
                progress.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progress.setVisibility(View.GONE);
                splash.setVisibility(View.GONE);
                if (loadFailed) {
                    return;
                }
                injectPrintFallback();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    loadFailed = true;
                    progress.setVisibility(View.GONE);
                    splash.setVisibility(View.GONE);
                    errorText.setText("网络未连接或页面加载失败\n请检查网络后重试");
                    errorBox.setVisibility(View.VISIBLE);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
            }
        });

        retry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadFailed = false;
                errorBox.setVisibility(View.GONE);
                splash.setVisibility(View.VISIBLE);
                webView.loadUrl(START_URL);
            }
        });

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(START_URL);
        }
    }

    /** 同域（本站）留在 App 内，其余链接一律交给系统浏览器。 */
    private boolean handleUrl(Uri uri) {
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (("http".equals(scheme) || "https".equals(scheme)) && MAIN_HOST.equals(host)) {
            return false;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
        }
        return true;
    }

    /**
     * WebView 不支持 window.print()：把它接到「用系统浏览器打开当前页」，
     * 用户可在浏览器里完成打印/另存 PDF。不修改网页源码，仅运行时注入。
     */
    private void injectPrintFallback() {
        final String js = "(function(){if(window.__ksPrintPatched)return;window.__ksPrintPatched=true;"
                + "var orig=window.print;window.print=function(){try{KSAndroidApp.openInBrowser();}"
                + "catch(e){if(orig)return orig.call(window);}};})();";
        webView.evaluateJavascript(js, null);
    }

    private class Bridge {
        @JavascriptInterface
        public void openInBrowser() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String url = webView == null ? null : webView.getUrl();
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url == null ? START_URL : url)));
                    } catch (Exception ignored) {
                    }
                }
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("KSAndroidApp");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
