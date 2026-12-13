package com.rickgram.NoBrowser

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.MenuItem
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class MainActivity : AppCompatActivity() {
    private lateinit var myWebView: WebView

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

        // Built-in back button has no effect as requested
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally no effect: consumes back presses without navigating or exiting
            }
        })

        // Set up the WebViewClient to update the URL in the Toolbar
        myWebView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                supportActionBar?.title = url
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
            if (scheme == "http" || scheme == "https") {
                myWebView.loadUrl(data.toString())
            } else {
                Toast.makeText(this, "Unsupported URL scheme", Toast.LENGTH_SHORT).show()
                myWebView.loadUrl("about:blank")
            }
        } else {
            // Load a default URL if no intent data is received
            myWebView.loadUrl("about:blank")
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
