package com.abuai.app

/**
 * Central application settings for the official Google Play Android app "Abu AI".
 */
object Config {
    const val APP_NAME = "Abu AI"
    const val PACKAGE_ID = "com.abuai.app"

    /**
     * Primary deployed Abu AI User web application URL.
     * Update this to your permanent HTTPS production domain before publishing to Google Play.
     * Note: Never point the Play Store APK at /admin.html — keep Admin strictly web-isolated.
     */
    const val PRODUCTION_WEB_URL =
        "https://ais-dev-7rf7ckxvd5z5ucngitwx4g-738007534055.asia-northeast1.run.app/user.html"

    /**
     * Local bundled fallback served via WebViewAssetLoader when offline or testing bundled assets.
     */
    const val BUNDLED_WEB_FALLBACK_URL =
        "https://appassets.androidplatform.net/assets/web/index.html"

    const val OFFLINE_ASSET_URL =
        "https://appassets.androidplatform.net/assets/offline.html"

    /**
     * Trusted hosts permitted to access the native Android JS bridge (AbuAiAndroid).
     */
    val TRUSTED_BRIDGE_HOSTS = setOf(
        "appassets.androidplatform.net",
        "ais-dev-7rf7ckxvd5z5ucngitwx4g-738007534055.asia-northeast1.run.app"
    )

    /**
     * Hosts kept inside the WebView (app domain + static bundled assets).
     */
    val IN_APP_HOSTS = TRUSTED_BRIDGE_HOSTS

    /**
     * Auth/OAuth domains allowed to open via Chrome Custom Tabs so Google Sign-In completes cleanly.
     */
    val AUTH_OAUTH_HOST_SUFFIXES = listOf(
        "accounts.google.com",
        "firebaseapp.com",
        "web.app"
    )
}
