package com.example.infina;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.clevertap.android.sdk.CTWebInterface;
import com.clevertap.android.sdk.CleverTapAPI;

/**
 * Activity that loads a web page with the CleverTap Web SDK integration.
 * Injects a {@link CTWebInterface} JavaScript bridge under the name "my_webview"
 * so the loaded page can fire CleverTap events directly from JavaScript.
 * All URL navigation stays within the WebView via a custom WebViewClient.
 * CleverTap debug logging is set to VERBOSE for easier testing.
 */
public class webViewTest extends AppCompatActivity {

    CleverTapAPI cleverTapDefaultInstance;
    WebView browser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        CleverTapAPI.setDebugLevel(CleverTapAPI.LogLevel.VERBOSE);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_web_view_test);

        cleverTapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());
        browser = findViewById(R.id.webView);
        browser.setWebViewClient(new MyBrowser());
        browser.getSettings().setJavaScriptEnabled(true);
        browser.addJavascriptInterface(new CTWebInterface(CleverTapAPI.getDefaultInstance(this)),"my_webview");
        browser.loadUrl("https://manishchilwal.github.io/WebIntegration/");
    }

    private class MyBrowser extends WebViewClient
    {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            view.loadUrl(url);
            return true;
        }
    }
}