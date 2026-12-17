package com.abuai.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import com.abuai.app.databinding.ActivityMainBinding
import org.json.JSONObject
import java.io.File
import java.net.URI

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adMobManager: AdMobManager
    private lateinit var connectivityObserver: ConnectivityObserver
    private lateinit var assetLoader: WebViewAssetLoader

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var cameraPhotoUri: Uri? = null
    private var pendingWebPermissionRequest: PermissionRequest? = null
    private var pageLoadError = false
    private var usingBundledAssets = false
    private var wasBackgrounded = false

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = filePathCallback ?: return@registerForActivityResult
            filePathCallback = null
            if (result.resultCode != RESULT_OK) {
                callback.onReceiveValue(null)
                return@registerForActivityResult
            }
            val data = result.data
            val clip = data?.clipData
            val uris = when {
                clip != null && clip.itemCount > 0 -> {
                    Array(clip.itemCount) { idx -> clip.getItemAt(idx).uri }
                }
                data?.data != null -> arrayOf(data.data!!)
                cameraPhotoUri != null -> arrayOf(cameraPhotoUri!!)
                else -> null
            }
            callback.onReceiveValue(uris)
            cameraPhotoUri = null
        }

    private val runtimePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val request = pendingWebPermissionRequest ?: return@registerForActivityResult
            pendingWebPermissionRequest = null
            val allowedResources = mutableListOf<String>()
            request.resources.forEach { res ->
                when (res) {
                    PermissionRequest.RESOURCE_VIDEO_CAPTURE -> {
                        if (grants[Manifest.permission.CAMERA] == true) allowedResources.add(res)
                    }
                    PermissionRequest.RESOURCE_AUDIO_CAPTURE -> {
                        if (grants[Manifest.permission.RECORD_AUDIO] == true) allowedResources.add(res)
                    }
                }
            }
            if (allowedResources.isNotEmpty()) {
                request.grant(allowedResources.toTypedArray())
            } else {
                request.deny()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        title = Config.APP_NAME

        adMobManager = AdMobManager(applicationContext)
        adMobManager.initializeIfConfigured()

        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        connectivityObserver = ConnectivityObserver(this) { isOnline ->
            if (isOnline) {
                adMobManager.onNetworkRestored()
                if (binding.offlineOverlay.visibility == View.VISIBLE && !usingBundledAssets) {
                    loadInitialTarget()
                }
            } else if (!usingBundledAssets && binding.loadingOverlay.visibility == View.VISIBLE) {
                showOfflineState("Internet connection lost. Reconnect to continue.")
            }
        }
        connectivityObserver.start()

        setupWebView()
        setupControls()
        setupBackNavigation()
        loadInitialTarget()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val wv = binding.webView
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowContentAccess = true
            allowFileAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = "$userAgentString AbuAI-Android/2.4.0"
        }

        wv.addJavascriptInterface(AbuAiJsBridge(), "AbuAiAndroid")

        wv.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            binding.swipeRefresh.isEnabled = scrollY == 0
        }

        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            handleDownload(url, userAgent, contentDisposition, mimeType)
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val uri = request?.url ?: return null
                if (uri.host == "appassets.androidplatform.net") {
                    return assetLoader.shouldInterceptRequest(uri)
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url ?: return false
                val scheme = url.scheme?.lowercase().orEmpty()
                if (scheme != "http" && scheme != "https") {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url)) }
                    return true
                }
                val host = url.host?.lowercase().orEmpty()
                if (Config.IN_APP_HOSTS.any { host == it || host.endsWith(".$it") }) {
                    // Never navigate the Play Store User APK to /admin.html
                    if (url.path?.startsWith("/admin", ignoreCase = true) == true) {
                        return true
                    }
                    return false
                }
                if (Config.AUTH_OAUTH_HOST_SUFFIXES.any { host == it || host.endsWith(".$it") }) {
                    openInCustomTab(url)
                    return true
                }
                openInCustomTab(url)
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                pageLoadError = false
                binding.offlineOverlay.visibility = View.GONE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                binding.swipeRefresh.isRefreshing = false
                if (!pageLoadError) {
                    binding.loadingOverlay.visibility = View.GONE
                    binding.offlineOverlay.visibility = View.GONE
                    injectBlobDownloadInterceptor()
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    pageLoadError = true
                    binding.swipeRefresh.isRefreshing = false
                    showOfflineState(error?.description?.toString() ?: getString(R.string.offline_subtitle))
                }
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?
            ): Boolean {
                // Route OAuth / Firebase Auth popups safely via Chrome Custom Tabs
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(this@MainActivity).apply {
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            popupView: WebView?,
                            req: WebResourceRequest?
                        ): Boolean {
                            req?.url?.let { openInCustomTab(it) }
                            destroy()
                            return true
                        }
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback

                val acceptTypes = fileChooserParams?.acceptTypes?.filter { it.isNotBlank() }.orEmpty()
                val mimeType = if (acceptTypes.size == 1) acceptTypes.first() else "*/*"

                val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = mimeType
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE)
                }

                val extraIntents = mutableListOf<Intent>()
                if (mimeType.startsWith("image/") || mimeType == "*/*") {
                    createCameraCaptureIntent()?.let { extraIntents.add(it) }
                }

                val chooser = Intent(Intent.ACTION_CHOOSER).apply {
                    putExtra(Intent.EXTRA_INTENT, pickIntent)
                    putExtra(Intent.EXTRA_TITLE, getString(R.string.app_name))
                    if (extraIntents.isNotEmpty()) {
                        putExtra(Intent.EXTRA_INITIAL_INTENTS, extraIntents.toTypedArray())
                    }
                }

                return runCatching {
                    fileChooserLauncher.launch(chooser)
                    true
                }.getOrElse {
                    filePathCallback = null
                    false
                }
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                if (request == null) return
                val needed = mutableListOf<String>()
                val alreadyGranted = mutableListOf<String>()

                request.resources.forEach { res ->
                    when (res) {
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE -> {
                            if (hasPermission(Manifest.permission.CAMERA)) {
                                alreadyGranted.add(res)
                            } else {
                                needed.add(Manifest.permission.CAMERA)
                            }
                        }
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE -> {
                            if (hasPermission(Manifest.permission.RECORD_AUDIO)) {
                                alreadyGranted.add(res)
                            } else {
                                needed.add(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                }

                if (needed.isEmpty()) {
                    if (alreadyGranted.isNotEmpty()) request.grant(alreadyGranted.toTypedArray()) else request.deny()
                } else {
                    pendingWebPermissionRequest = request
                    runtimePermissionLauncher.launch(needed.toTypedArray())
                }
            }
        }
    }

    private fun hasPermission(perm: String): Boolean =
        ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED

    private fun createCameraCaptureIntent(): Intent? {
        if (!hasPermission(Manifest.permission.CAMERA)) return null
        return runCatching {
            val photoFile = File.createTempFile("abu_ai_capture_", ".jpg", cacheDir)
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
            cameraPhotoUri = uri
            Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
        }.getOrNull()
    }

    private fun setupControls() {
        binding.swipeRefresh.setOnRefreshListener {
            binding.webView.reload()
        }

        binding.retryButton.setOnClickListener {
            usingBundledAssets = false
            loadInitialTarget()
        }

        binding.openLocalButton.visibility =
            if (hasBundledWebAssets()) View.VISIBLE else View.GONE

        binding.openLocalButton.setOnClickListener {
            usingBundledAssets = true
            binding.offlineOverlay.visibility = View.GONE
            binding.loadingOverlay.visibility = View.VISIBLE
            binding.webView.loadUrl(Config.BUNDLED_WEB_FALLBACK_URL)
        }
    }

    private fun hasBundledWebAssets(): Boolean =
        runCatching { assets.list("web")?.contains("index.html") == true }.getOrDefault(false)

    private fun loadInitialTarget() {
        if (connectivityObserver.isOnline()) {
            usingBundledAssets = false
            binding.offlineOverlay.visibility = View.GONE
            binding.loadingOverlay.visibility = View.VISIBLE
            binding.webView.loadUrl(Config.PRODUCTION_WEB_URL)
        } else if (hasBundledWebAssets()) {
            usingBundledAssets = true
            binding.offlineOverlay.visibility = View.GONE
            binding.loadingOverlay.visibility = View.VISIBLE
            binding.webView.loadUrl(Config.BUNDLED_WEB_FALLBACK_URL)
        } else {
            showOfflineState(getString(R.string.offline_subtitle))
        }
    }

    private fun showOfflineState(reason: String) {
        binding.loadingOverlay.visibility = View.GONE
        binding.offlineReasonText.text = reason
        binding.offlineOverlay.visibility = View.VISIBLE
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    private fun openInCustomTab(uri: Uri) {
        runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(this, uri)
        }.onFailure {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        }
    }

    private fun handleDownload(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String
    ) {
        if (url.startsWith("data:")) {
            saveDataUrlToDownloads(url, URLUtil.guessFileName(url, contentDisposition, mimeType))
            return
        }
        if (url.startsWith("blob:")) {
            // Blob exports (WebM video) are handled by injectBlobDownloadInterceptor()
            Toast.makeText(this, "Preparing Abu AI file export...", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val filename = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                addRequestHeader("User-Agent", userAgent)
                setTitle(filename)
                setDescription(Config.APP_NAME)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
            }
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(this, "Downloading $filename", Toast.LENGTH_SHORT).show()
        }
    }

    private fun injectBlobDownloadInterceptor() {
        val script = """
            (function() {
              if (window.__abuAiBlobHooked) return;
              window.__abuAiBlobHooked = true;
              var origClick = HTMLAnchorElement.prototype.click;
              HTMLAnchorElement.prototype.click = function() {
                var href = this.href || '';
                var name = this.download || 'abu_ai_export';
                if (href.indexOf('blob:') === 0 && window.AbuAiAndroid && window.AbuAiAndroid.saveBase64Download) {
                  fetch(href).then(function(r) { return r.blob(); }).then(function(blob) {
                    var reader = new FileReader();
                    reader.onloadend = function() {
                      if (typeof reader.result === 'string') {
                        window.AbuAiAndroid.saveBase64Download(reader.result, name);
                      }
                    };
                    reader.readAsDataURL(blob);
                  }).catch(function() {});
                  return;
                }
                return origClick.apply(this, arguments);
              };
            })();
        """.trimIndent()
        binding.webView.evaluateJavascript(script, null)
    }

    private fun saveDataUrlToDownloads(dataUrl: String, suggestedName: String) {
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx <= 0) return
        val header = dataUrl.substring(5, commaIdx)
        val mime = header.substringBefore(';').ifBlank { "application/octet-stream" }
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime).orEmpty()
        val finalName = if (suggestedName.contains('.')) suggestedName else "$suggestedName.${ext.ifBlank { "bin" }}"
        val bytes = runCatching { Base64.decode(dataUrl.substring(commaIdx + 1), Base64.DEFAULT) }.getOrNull() ?: return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, finalName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
                contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dir.mkdirs()
                File(dir, finalName).writeBytes(bytes)
            }
            Toast.makeText(this, "Saved $finalName to Downloads", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isTrustedWebOrigin(): Boolean {
        val currentUrl = binding.webView.url ?: return false
        val host = runCatching { URI(currentUrl).host?.lowercase() }.getOrNull() ?: return false
        return Config.TRUSTED_BRIDGE_HOSTS.any { host == it || host.endsWith(".$it") }
    }

    private fun dispatchWindowEvent(eventName: String, payloadJson: JSONObject) {
        val safeName = JSONObject.quote(eventName)
        val script = "window.dispatchEvent(new CustomEvent($safeName, { detail: $payloadJson }));"
        runOnUiThread {
            if (isTrustedWebOrigin()) {
                binding.webView.evaluateJavascript(script, null)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (wasBackgrounded) {
            wasBackgrounded = false
            adMobManager.maybeShowAppOpen(this, "APP_OPEN_FOREGROUND_RESUME")
        }
    }

    override fun onStop() {
        super.onStop()
        wasBackgrounded = true
    }

    override fun onDestroy() {
        connectivityObserver.stop()
        adMobManager.destroy()
        super.onDestroy()
    }

    /**
     * Trusted JavaScript Bridge exposed to verified Abu AI web origins only.
     */
    inner class AbuAiJsBridge {
        @JavascriptInterface
        fun isAndroidApp(): Boolean = true

        @JavascriptInterface
        fun isAdMobConfigured(): Boolean = AdMobConfig.isAppConfigured(applicationContext)

        @JavascriptInterface
        fun isPlacementEnabled(placementKey: String): Boolean =
            AdMobConfig.isPlacementConfigured(applicationContext, placementKey)

        @JavascriptInterface
        fun showBanner(placementKey: String): Boolean {
            var shown = false
            val latch = java.util.concurrent.CountDownLatch(1)
            runOnUiThread {
                shown = if (isTrustedWebOrigin()) {
                    adMobManager.showBanner(this@MainActivity, binding.adBannerContainer, placementKey)
                } else {
                    false
                }
                latch.countDown()
            }
            runCatching { latch.await(400, java.util.concurrent.TimeUnit.MILLISECONDS) }
            return shown
        }

        @JavascriptInterface
        fun hideBanner() {
            runOnUiThread {
                adMobManager.hideBanner(binding.adBannerContainer)
            }
        }

        @JavascriptInterface
        fun showInterstitial(placementKey: String): Boolean {
            var shown = false
            val latch = java.util.concurrent.CountDownLatch(1)
            runOnUiThread {
                shown = if (isTrustedWebOrigin()) {
                    adMobManager.showInterstitial(this@MainActivity, placementKey) {
                        dispatchWindowEvent("abuai:interstitialClosed", JSONObject().put("placementKey", placementKey))
                    }
                } else {
                    false
                }
                latch.countDown()
            }
            runCatching { latch.await(400, java.util.concurrent.TimeUnit.MILLISECONDS) }
            return shown
        }

        @JavascriptInterface
        fun showRewarded(placementKey: String): Boolean {
            var shown = false
            val latch = java.util.concurrent.CountDownLatch(1)
            runOnUiThread {
                shown = if (isTrustedWebOrigin()) {
                    adMobManager.showRewarded(this@MainActivity, placementKey) { earned, errMsg ->
                        val payload = JSONObject()
                            .put("placementKey", placementKey)
                            .put("earned", earned)
                        if (errMsg != null) payload.put("error", errMsg)
                        dispatchWindowEvent("abuai:rewardedResult", payload)
                    }
                } else {
                    false
                }
                latch.countDown()
            }
            runCatching { latch.await(400, java.util.concurrent.TimeUnit.MILLISECONDS) }
            return shown
        }

        @JavascriptInterface
        fun saveBase64Download(dataUrl: String, fileName: String) {
            runOnUiThread {
                if (isTrustedWebOrigin()) {
                    saveDataUrlToDownloads(dataUrl, fileName)
                }
            }
        }
    }
}
