package com.example.eduflow_soft_eng;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

/**
 * AI Assistant Activity - Opens Gemini in an in-app WebView
 * 
 * Features:
 * - Full-featured WebView for Gemini AI chat
 * - Loading progress indicator
 * - Back navigation handling
 * - JavaScript enabled for better interaction
 */
public class AIAssistantActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;
    private TextView tvLoadingText;
    private Toolbar toolbar;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_assistant);

        initializeViews();
        setupToolbar();
        setupWebView();
        loadGemini();
    }

    private void initializeViews() {
        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        tvLoadingText = findViewById(R.id.tvLoadingText);
        toolbar = findViewById(R.id.toolbar);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("AI Assistant");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        
        toolbar.setNavigationOnClickListener(v -> {
            if (webView.canGoBack()) {
                webView.goBack();
            } else {
                finish();
            }
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings webSettings = webView.getSettings();
        
        // Enable JavaScript for interactive features
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setDatabaseEnabled(true);
        
        // Enable zoom controls
        webSettings.setSupportZoom(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);
        
        // Enable responsive design
        webSettings.setUseWideViewPort(true);
        webSettings.setLoadWithOverviewMode(true);
        
        // Enable file access for uploads
        webSettings.setAllowFileAccess(true);
        webSettings.setAllowContentAccess(true);
        
        // Set user agent to desktop for better Gemini experience
        String userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36";
        webSettings.setUserAgentString(userAgent);
        
        // Setup WebView client
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Handle navigation within the same domain
                if (request.getUrl().toString().contains("gemini.google.com") ||
                    request.getUrl().toString().contains("google.com")) {
                    return false; // Let WebView handle it
                }
                return true; // Block external links
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Hide loading overlay
                findViewById(R.id.loadingContainer).setVisibility(View.GONE);
                findViewById(R.id.progressBarHorizontal).setVisibility(View.GONE);
                
                // Inject custom CSS for better mobile experience
                injectCustomCSS();
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                showErrorPage();
            }
        });
        
        // Setup Chrome client for progress
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                super.onProgressChanged(view, newProgress);
                findViewById(R.id.progressBarHorizontal).setVisibility(View.VISIBLE);
                
                if (newProgress < 100) {
                    tvLoadingText.setText("Loading AI Assistant... " + newProgress + "%");
                } else {
                    findViewById(R.id.progressBarHorizontal).setVisibility(View.GONE);
                }
            }
        });
    }

    private void loadGemini() {
        // Show loading overlay
        findViewById(R.id.loadingContainer).setVisibility(View.VISIBLE);
        
        // Load Gemini with a direct URL
        String geminiUrl = "https://gemini.google.com";
        webView.loadUrl(geminiUrl);
        
        Toast.makeText(this, "Loading AI Assistant...", Toast.LENGTH_SHORT).show();
    }

    private void injectCustomCSS() {
        // Inject CSS to improve mobile experience
        String css = "javascript:(function() {" +
            "var style = document.createElement('style');" +
            "style.innerHTML = 'body { font-size: 16px !important; } " +
            ".chat-message { max-width: 90% !important; } " +
            "input[type=\"text\"], textarea { font-size: 16px !important; }';" +
            "document.head.appendChild(style);" +
            "})()";
        
        webView.evaluateJavascript(css, null);
    }

    private void showErrorPage() {
        String errorHtml = "<!DOCTYPE html><html><head><title>Error</title><style>" +
            "body { font-family: Arial, sans-serif; text-align: center; padding: 50px; background: #f5f5f5; }" +
            ".error-container { background: white; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }" +
            ".error-icon { font-size: 48px; margin-bottom: 20px; }" +
            ".error-title { color: #d32f2f; margin-bottom: 10px; }" +
            ".error-message { color: #666; margin-bottom: 20px; }" +
            ".retry-btn { background: #1976d2; color: white; border: none; padding: 12px 24px; border-radius: 6px; cursor: pointer; font-size: 16px; }" +
            ".retry-btn:hover { background: #1565c0; }" +
            "</style></head><body>" +
            "<div class='error-container'>" +
            "<div class='error-icon'>🤖</div>" +
            "<h2 class='error-title'>AI Assistant Unavailable</h2>" +
            "<p class='error-message'>Unable to connect to AI Assistant. Please check your internet connection and try again.</p>" +
            "<button class='retry-btn' onclick='location.reload()'>Retry</button>" +
            "</div></body></html>";
        
        webView.loadDataWithBaseURL(null, errorHtml, "text/html", "UTF-8", null);
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        // Clean up WebView resources
        if (webView != null) {
            webView.clearHistory();
            webView.clearCache(true);
            webView.loadUrl("about:blank");
            webView.onPause();
            webView.removeAllViews();
            webView.destroyDrawingCache();
            webView.destroy();
        }
        super.onDestroy();
    }
}
