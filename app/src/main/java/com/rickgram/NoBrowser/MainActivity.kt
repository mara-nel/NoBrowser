package com.rickgram.NoBrowser

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.MenuItem
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class MainActivity : AppCompatActivity() {
    private lateinit var myWebView: WebView
    private var lastToastTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Set up the Toolbar
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        // Initialize WebView
        myWebView = findViewById(R.id.webview)

        // Security & Anti-Distraction settings
        myWebView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true // Fixes "Application error: a client-side exception has occurred" on Next.js/React sites
            databaseEnabled = true   // Enables sandboxed IndexedDB storage for modern web apps
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = true // Prevent autoplaying audio/video
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }

        // Bridge for anti-distraction filter notifications
        myWebView.addJavascriptInterface(
            ContentFilter.JsBridge { _ ->
                showBlockedToast()
            },
            ContentFilter.JAVASCRIPT_INTERFACE_NAME
        )

        // Built-in back button has no effect as requested
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally no effect: consumes back presses without navigating or exiting
            }
        })

        // Set up the WebViewClient
        myWebView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                if (!UrlPolicy.isAllowedUrl(url)) {
                    showBlockedToast()
                    return true
                }
                return false
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                if (!UrlPolicy.isAllowedUrl(url)) {
                    showBlockedToast()
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (url != null) {
                    if (UrlPolicy.isRestrictedDomain(url) && !UrlPolicy.isAllowedUrl(url)) {
                        view.stopLoading()
                        view.loadDataWithBaseURL(
                            "about:blank",
                            UrlPolicy.getBlockedHtml(url),
                            "text/html",
                            "UTF-8",
                            null
                        )
                        showBlockedToast()
                        return
                    }
                    ContentFilter.inject(view)
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                if (UrlPolicy.isRestrictedDomain(url)) {
                    if (!UrlPolicy.isAllowedUrl(url)) {
                        view.loadDataWithBaseURL(
                            "about:blank",
                            UrlPolicy.getBlockedHtml(url),
                            "text/html",
                            "UTF-8",
                            null
                        )
                        val domain = UrlPolicy.getDomainLabel(url)
                        supportActionBar?.title = "Blocked: $domain Feed"
                        return
                    }
                    ContentFilter.inject(view)
                } else {
                    ContentFilter.inject(view)
                }
                supportActionBar?.title = url
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                if (url != null && UrlPolicy.isRestrictedDomain(url) && !UrlPolicy.isAllowedUrl(url)) {
                    view.stopLoading()
                    view.loadDataWithBaseURL(
                        "about:blank",
                        UrlPolicy.getBlockedHtml(url),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    showBlockedToast()
                }
            }
        }

        // Set up the DownloadListener
        myWebView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            val request = DownloadManager.Request(Uri.parse(url))

            // Setting the download file type
            request.setMimeType(mimeType)
            request.addRequestHeader("User-Agent", userAgent)
            request.setDescription("Downloading file...")

            // Security: Sanitize filename to prevent path traversal
            val fileName = contentDisposition.substringAfter("filename=", "downloaded_file")
                .replace("\"", "")
                .substringAfterLast("/")
                .substringAfterLast("\\")

            request.setTitle(fileName)
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)

            // On Android 10+, WRITE_EXTERNAL_STORAGE is not required for DIRECTORY_DOWNLOADS using DownloadManager
            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                fileName
            )

            val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadManager.enqueue(request)

            Toast.makeText(applicationContext, "Downloading File...", Toast.LENGTH_LONG).show()
        }

        // Handle initial intent
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) {
            myWebView.loadUrl("about:blank")
            return
        }

        val action = intent.action
        val data = intent.data

        if (action == Intent.ACTION_VIEW && data != null) {
            val scheme = data.scheme
            val urlString = data.toString()
            if (scheme == "http" || scheme == "https") {
                if (UrlPolicy.isAllowedUrl(urlString)) {
                    myWebView.loadUrl(urlString)
                } else {
                    showBlockedToast()
                    myWebView.loadDataWithBaseURL(
                        "about:blank",
                        UrlPolicy.getBlockedHtml(urlString),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    val domain = UrlPolicy.getDomainLabel(urlString)
                    supportActionBar?.title = "Blocked: $domain Feed"
                }
            } else {
                Toast.makeText(this, "Unsupported URL scheme", Toast.LENGTH_SHORT).show()
                myWebView.loadUrl("about:blank")
            }
        } else {
            // Load a default URL if no intent data is received
            myWebView.loadUrl("about:blank")
        }
    }

    private fun showBlockedToast(message: String = "Browsing restricted: Only direct content links can be opened.") {
        val now = System.currentTimeMillis()
        if (now - lastToastTime > 2000L) {
            lastToastTime = now
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_share -> {
                shareCurrentUrl()
                true
            }
            R.id.action_refresh -> {
                refreshPage()
                true
            }
            R.id.action_close -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun shareCurrentUrl() {
        val currentUrl = myWebView.url
        if (currentUrl != null) {
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, currentUrl)
                type = "text/plain"
            }
            startActivity(Intent.createChooser(shareIntent, "Share URL via"))
        }
    }

    private fun refreshPage() {
        myWebView.reload()
    }
}
