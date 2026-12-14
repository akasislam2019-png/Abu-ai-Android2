package com.abuai.app

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlin.math.min

/**
 * Policy-compliant Google AdMob orchestrator.
 * - Safely skips initialization and all ad requests whenever ADMOB_APP_ID / placement unitIds are unset.
 * - Enforces global cooldowns on Interstitial and App Open formats to protect UX and Play compliance.
 * - Rewards are emitted ONLY inside Google AdMob's OnUserEarnedRewardListener.
 * - Automatically retries loading failed placements with exponential backoff and online recovery.
 */
class AdMobManager(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var sdkInitialized = false

    private val interstitialAds = mutableMapOf<String, InterstitialAd>()
    private val interstitialRetryCounts = mutableMapOf<String, Int>()
    private var lastInterstitialShownAt = 0L

    private val rewardedAds = mutableMapOf<String, RewardedAd>()
    private val rewardedRetryCounts = mutableMapOf<String, Int>()

    private var appOpenAd: AppOpenAd? = null
    private var lastAppOpenShownAt = 0L

    private var currentBannerView: AdView? = null

    fun initializeIfConfigured() {
        if (sdkInitialized || !AdMobConfig.isAppConfigured(appContext)) return
        sdkInitialized = true
        MobileAds.initialize(appContext) {
            preloadConfiguredAds()
        }
    }

    fun onNetworkRestored() {
        if (!AdMobConfig.isAppConfigured(appContext)) return
        if (!sdkInitialized) {
            initializeIfConfigured()
        } else {
            preloadConfiguredAds()
        }
    }

    private fun preloadConfiguredAds() {
        AdMobConfig.PLACEMENTS.forEach { placement ->
            if (!AdMobConfig.isPlacementConfigured(appContext, placement.key)) return@forEach
            when (placement.format) {
                AdMobConfig.AdFormat.INTERSTITIAL -> preloadInterstitial(placement.key)
                AdMobConfig.AdFormat.REWARDED -> preloadRewarded(placement.key)
                AdMobConfig.AdFormat.APP_OPEN -> preloadAppOpen(placement.key)
                AdMobConfig.AdFormat.BANNER,
                AdMobConfig.AdFormat.NATIVE -> Unit
            }
        }
    }

    fun showBanner(
        activity: Activity,
        container: FrameLayout,
        placementKey: String
    ): Boolean {
        if (!AdMobConfig.isPlacementConfigured(appContext, placementKey)) {
            hideBanner(container)
            return false
        }
        val placement = AdMobConfig.getPlacement(placementKey) ?: return false
        if (placement.format != AdMobConfig.AdFormat.BANNER) return false

        initializeIfConfigured()
        hideBanner(container)

        val adView = AdView(activity).apply {
            adUnitId = placement.unitId.trim()
            setAdSize(AdSize.BANNER)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    container.visibility = View.VISIBLE
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    container.visibility = View.GONE
                }
            }
        }
        currentBannerView = adView
        container.removeAllViews()
        container.addView(adView)
        container.visibility = View.VISIBLE
        adView.loadAd(AdRequest.Builder().build())
        return true
    }

    fun hideBanner(container: FrameLayout) {
        currentBannerView?.destroy()
        currentBannerView = null
        container.removeAllViews()
        container.visibility = View.GONE
    }

    fun preloadInterstitial(placementKey: String) {
        if (!AdMobConfig.isPlacementConfigured(appContext, placementKey)) return
        if (interstitialAds.containsKey(placementKey)) return
        val unitId = AdMobConfig.getPlacement(placementKey)?.unitId?.trim().orEmpty()
        if (unitId.isEmpty()) return

        InterstitialAd.load(
            appContext,
            unitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialRetryCounts[placementKey] = 0
                    interstitialAds[placementKey] = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAds.remove(placementKey)
                    val attempt = (interstitialRetryCounts[placementKey] ?: 0) + 1
                    interstitialRetryCounts[placementKey] = attempt
                    val delayMs = min(AdMobConfig.MAX_RETRY_BACKOFF_MS, (1L shl min(attempt, 6)) * 1000L)
                    mainHandler.postDelayed({ preloadInterstitial(placementKey) }, delayMs)
                }
            }
        )
    }

    fun showInterstitial(
        activity: Activity,
        placementKey: String,
        onFinished: () -> Unit
    ): Boolean {
        if (!AdMobConfig.isPlacementConfigured(appContext, placementKey)) return false
        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownAt < AdMobConfig.MIN_INTERSTITIAL_COOLDOWN_MS) {
            return false
        }
        val ad = interstitialAds.remove(placementKey)
        if (ad == null) {
            preloadInterstitial(placementKey)
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastInterstitialShownAt = System.currentTimeMillis()
                preloadInterstitial(placementKey)
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadInterstitial(placementKey)
                onFinished()
            }
        }
        ad.show(activity)
        return true
    }

    fun preloadRewarded(placementKey: String) {
        if (!AdMobConfig.isPlacementConfigured(appContext, placementKey)) return
        if (rewardedAds.containsKey(placementKey)) return
        val unitId = AdMobConfig.getPlacement(placementKey)?.unitId?.trim().orEmpty()
        if (unitId.isEmpty()) return

        RewardedAd.load(
            appContext,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedRetryCounts[placementKey] = 0
                    rewardedAds[placementKey] = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAds.remove(placementKey)
                    val attempt = (rewardedRetryCounts[placementKey] ?: 0) + 1
                    rewardedRetryCounts[placementKey] = attempt
                    val delayMs = min(AdMobConfig.MAX_RETRY_BACKOFF_MS, (1L shl min(attempt, 6)) * 1000L)
                    mainHandler.postDelayed({ preloadRewarded(placementKey) }, delayMs)
                }
            }
        )
    }

    fun showRewarded(
        activity: Activity,
        placementKey: String,
        onResult: (earned: Boolean, errorMessage: String?) -> Unit
    ): Boolean {
        if (!AdMobConfig.isPlacementConfigured(appContext, placementKey)) return false
        val ad = rewardedAds.remove(placementKey)
        if (ad == null) {
            preloadRewarded(placementKey)
            return false
        }
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewarded(placementKey)
                onResult(rewardEarned, if (rewardEarned) null else "Ad dismissed before reward completion.")
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadRewarded(placementKey)
                onResult(false, error.message)
            }
        }
        ad.show(activity) {
            // Granted strictly inside AdMob's verified reward callback
            rewardEarned = true
        }
        return true
    }

    fun preloadAppOpen(placementKey: String) {
        if (!AdMobConfig.isPlacementConfigured(appContext, placementKey)) return
        if (appOpenAd != null) return
        val unitId = AdMobConfig.getPlacement(placementKey)?.unitId?.trim().orEmpty()
        if (unitId.isEmpty()) return

        AppOpenAd.load(
            appContext,
            unitId,
            AdRequest.Builder().build(),
            AppOpenAd.APP_OPEN_AD_ORIENTATION_PORTRAIT,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    appOpenAd = null
                }
            }
        )
    }

    fun maybeShowAppOpen(activity: Activity, placementKey: String = "APP_OPEN_FOREGROUND_RESUME") {
        if (!AdMobConfig.isPlacementConfigured(appContext, placementKey)) return
        val now = System.currentTimeMillis()
        if (now - lastAppOpenShownAt < AdMobConfig.APP_OPEN_COOLDOWN_MS) return
        val ad = appOpenAd ?: return
        appOpenAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastAppOpenShownAt = System.currentTimeMillis()
                preloadAppOpen(placementKey)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadAppOpen(placementKey)
            }
        }
        ad.show(activity)
    }

    fun destroy() {
        currentBannerView?.destroy()
        currentBannerView = null
        mainHandler.removeCallbacksAndMessages(null)
    }
}
