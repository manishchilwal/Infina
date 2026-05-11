package com.example.infina;

import android.os.Bundle;
import android.webkit.WebView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Activity that renders an HTML string in a WebView.
 * The HTML content is passed via the "htmlContent" Intent extra,
 * which is sourced from the "html_body" CleverTap remote variable in MainActivity.
 * JavaScript is enabled to support dynamic HTML content.
 * Shows an error page if the content is null.
 */
public class HtmlPageActivity extends AppCompatActivity {

    WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_html_page);

        String htmlContent = getIntent().getStringExtra("htmlContent");

        WebView webView = findViewById(R.id.webView);
        webView.getSettings().setJavaScriptEnabled(true);

        if (htmlContent != null) {
            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null);
        } else {
            webView.loadData("<h1>Error loading content</h1>", "text/html", "UTF-8");
        }

    }
}
