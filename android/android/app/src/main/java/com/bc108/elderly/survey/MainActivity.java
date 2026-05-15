package com.bc108.elderly.survey;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        // 进度条
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                8
        ));
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);

        // WebView
        webView = new WebView(this);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        // 启用 JavaScript 调试
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSupportZoom(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setDatabaseEnabled(true);
        settings.setUserAgentString(settings.getUserAgentString() + " SurveyApp/1.0");

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
        }

        // 注册 Android Bridge，供 JS 调用以更新 token
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void updateAuth(String username, String newPassword) {
                // 通过 evaluateJavascript 更新，但 Android Bridge 可以直接操作
                // 用桥接方式让 JS 获取结果
            }
        }, "SurveyApp");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && (url.startsWith("https://bc108.com") || url.startsWith("http://bc108.com"))) {
                    view.loadUrl(url);
                    return false;
                }
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                progressBar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                // 每次页面加载完后注入修复脚本
                injectPasswordFixScript(view);
            }

            @Override
            public void onReceivedSslError(WebView view, android.webkit.SslErrorHandler handler, android.net.http.SslError error) {
                handler.proceed();
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                if (newProgress == 100) {
                    progressBar.setVisibility(View.GONE);
                }
            }
        });

        root.addView(webView);
        root.addView(progressBar);
        setContentView(root);

        // 加载管理后台登录页
        webView.loadUrl("https://bc108.com/survey/admin/login");
    }

    /**
     * 注入修复脚本：拦截 axios PUT /admin/change-password 响应，
     * 成功后自动更新 localStorage 中的 survey_admin_auth token
     */
    private void injectPasswordFixScript(WebView view) {
        String script =
            "(function() {" +
            "  if (window.__passwordFixInstalled) return;" +
            "  window.__passwordFixInstalled = true;" +
            "  var origPut = window.axios && window.axios.put;" +
            "  if (!origPut) {" +
            "    window.__passwordFixInstalled = false;" +
            "    return;" +
            "  }" +
            "  window.axios.put = function(url, data, config) {" +
            "    return origPut.call(window.axios, url, data, config).then(function(response) {" +
            "      if (url.indexOf('/admin/change-password') >= 0 && response.data && response.data.code === 200) {" +
            "        var storedAuth = localStorage.getItem('survey_admin_auth');" +
            "        var newPassword = data && data.newPassword;" +
            "        if (storedAuth && newPassword) {" +
            "          try {" +
            "            var decoded = atob(storedAuth);" +
            "            var sep = decoded.indexOf('%3A') >= 0 ? '%3A' : ':';" +
            "            var colonIdx = decoded.indexOf(sep);" +
            "            if (colonIdx > 0) {" +
            "              var username = decoded.substring(0, colonIdx);" +
            "              var newToken = window.btoa(unescape(encodeURIComponent(username + ':' + newPassword)));" +
            "              localStorage.setItem('survey_admin_auth', newToken);" +
            "            }" +
            "          } catch(e) {}" +
            "        }" +
            "      }" +
            "      return response;" +
            "    });" +
            "  };" +
            "})();";

        view.evaluateJavascript(script, null);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView != null && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
