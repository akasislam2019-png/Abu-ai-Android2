package com.abuai.app

import android.content.Context

/**
 * SINGLE CENTRAL ADMOB CONFIGURATION FILE FOR ABU AI
 * --------------------------------------------------
 * Manage all Google AdMob IDs and up to 30 named placements from this one file.
 *
 * IMPORTANT SECURITY & POLICY RULES:
 * - Zero fake production AdMob IDs are embedded here.
 * - Any placement whose unitId is empty ("") or invalid is safely disabled without crashing.
 * - Replace ADMOB_APP_ID (here + admob.properties) and individual placement unitIds with your
 *   real AdMob Console IDs before publishing a monetized build on Google Play.
 * - Never display multiple ads simultaneously or interrupt active user input / rendering.
 */
object AdMobConfig {

    /**
     * Master AdMob App ID (format: ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY).
     * Also pass ADMOB_APP_ID in admob.properties so AndroidManifest.xml receives the exact value.
     */
    const val ADMOB_APP_ID: String = BuildConfig.ADMOB_APP_ID

    /**
     * Global policy safeguards (Google Play & AdMob compliant).
     */
    const val MIN_INTERSTITIAL_COOLDOWN_MS: Long = 90_000L // Never show back-to-back interstitials
    const val APP_OPEN_COOLDOWN_MS: Long = 4 * 60 * 60 * 1000L // Max 1 App Open ad per 4h
    const val MAX_RETRY_BACKOFF_MS: Long = 64_000L

    enum class AdFormat {
        BANNER,
        INTERSTITIAL,
        REWARDED,
        APP_OPEN,
        NATIVE
    }

    data class AdPlacement(
        val slotNumber: Int,
        val key: String,
        val format: AdFormat,
        val screenLabel: String,
        val unitId: String,
        val enabled: Boolean = true
    )

    private val APP_ID_REGEX = Regex("^ca-app-pub-\\d{16}~\\d{10}$")
    private val UNIT_ID_REGEX = Regex("^ca-app-pub-\\d{16}/\\d{10}$")

    /**
     * Exact 30 structured AdMob ad placements across Abu AI screens and user journeys.
     * To activate a placement, paste its real AdMob Ad Unit ID (ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY).
     * Leave unitId = "" to keep that placement safely disabled.
     */
    val PLACEMENTS: List<AdPlacement> = listOf(
        // ==================== 1..10: BANNER PLACEMENTS (10) ====================
        AdPlacement(1,  "BANNER_HOME",               AdFormat.BANNER,       "Home Dashboard Bottom",       ""),
        AdPlacement(2,  "BANNER_AI_CHAT",            AdFormat.BANNER,       "AI Chat Workspace",           ""),
        AdPlacement(3,  "BANNER_IMAGE_STUDIO",       AdFormat.BANNER,       "AI Image Generator",          ""),
        AdPlacement(4,  "BANNER_VIDEO_STUDIO",       AdFormat.BANNER,       "AI Video Generator",          ""),
        AdPlacement(5,  "BANNER_MINI_TOOLS",         AdFormat.BANNER,       "Mini Writing Tools",          ""),
        AdPlacement(6,  "BANNER_CREATIONS",          AdFormat.BANNER,       "My Creations Gallery",        ""),
        AdPlacement(7,  "BANNER_ACCOUNT",            AdFormat.BANNER,       "Account Profile",             ""),
        AdPlacement(8,  "BANNER_CREDITS",            AdFormat.BANNER,       "Credits & Plans",             ""),
        AdPlacement(9,  "BANNER_HELP",               AdFormat.BANNER,       "Help & Support",              ""),
        AdPlacement(10, "BANNER_NOTIFICATIONS",      AdFormat.BANNER,       "Notifications Drawer",        ""),

        // ==================== 11..18: INTERSTITIAL PLACEMENTS (8) ====================
        AdPlacement(11, "INTERSTITIAL_POST_GENERATE",    AdFormat.INTERSTITIAL, "After AI Generation Complete", ""),
        AdPlacement(12, "INTERSTITIAL_IMAGE_EXPORT",     AdFormat.INTERSTITIAL, "After Image PNG Export",       ""),
        AdPlacement(13, "INTERSTITIAL_VIDEO_EXPORT",     AdFormat.INTERSTITIAL, "After Video WebM Export",      ""),
        AdPlacement(14, "INTERSTITIAL_TOOL_COMPLETE",    AdFormat.INTERSTITIAL, "After Mini Tool Output",       ""),
        AdPlacement(15, "INTERSTITIAL_CHAT_SWITCH",      AdFormat.INTERSTITIAL, "Switch Chat Session",          ""),
        AdPlacement(16, "INTERSTITIAL_CREATIONS_EXIT",   AdFormat.INTERSTITIAL, "Exit Creations Detail",        ""),
        AdPlacement(17, "INTERSTITIAL_TEMPLATE_APPLY",   AdFormat.INTERSTITIAL, "Apply Prompt Template",        ""),
        AdPlacement(18, "INTERSTITIAL_HISTORY_LOAD",     AdFormat.INTERSTITIAL, "Open Saved Creation History",  ""),

        // ==================== 19..24: REWARDED VIDEO PLACEMENTS (6) ====================
        AdPlacement(19, "REWARDED_CREDITS_EARN",         AdFormat.REWARDED,     "Earn AI Credits Modal",        ""),
        AdPlacement(20, "REWARDED_VIDEO_UNLOCK",         AdFormat.REWARDED,     "Unlock Extra Daily Video",     ""),
        AdPlacement(21, "REWARDED_IMAGE_HD_BOOST",       AdFormat.REWARDED,     "Bonus Image Export Credits",   ""),
        AdPlacement(22, "REWARDED_TOOL_BONUS",           AdFormat.REWARDED,     "Bonus Mini Tool Credits",      ""),
        AdPlacement(23, "REWARDED_DAILY_STREAK",         AdFormat.REWARDED,     "Daily Rewarded Check-In",      ""),
        AdPlacement(24, "REWARDED_EXTRA_EXPORT",         AdFormat.REWARDED,     "Extra Batch Export Reward",    ""),

        // ==================== 25..27: APP OPEN PLACEMENTS (3) ====================
        AdPlacement(25, "APP_OPEN_COLD_START",           AdFormat.APP_OPEN,     "Cold Launch Return",           ""),
        AdPlacement(26, "APP_OPEN_FOREGROUND_RESUME",    AdFormat.APP_OPEN,     "App Resume From Background",   ""),
        AdPlacement(27, "APP_OPEN_SESSION_RETURN",       AdFormat.APP_OPEN,     "Long Idle Return",             ""),

        // ==================== 28..30: NATIVE PLACEMENTS (3) ====================
        AdPlacement(28, "NATIVE_HOME_FEED",              AdFormat.NATIVE,       "Home Quick Ideas Feed",        ""),
        AdPlacement(29, "NATIVE_CREATIONS_GALLERY",      AdFormat.NATIVE,       "Creations Gallery Grid Card",  ""),
        AdPlacement(30, "NATIVE_TEMPLATES_LIST",         AdFormat.NATIVE,       "Templates & Prompts Card",     "")
    )

    private val PLACEMENT_MAP: Map<String, AdPlacement> = PLACEMENTS.associateBy { it.key }

    fun resolvedAppId(context: Context): String {
        if (APP_ID_REGEX.matches(ADMOB_APP_ID.trim())) return ADMOB_APP_ID.trim()
        return runCatching {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_META_DATA
            )
            val meta = appInfo.metaData?.getString("com.google.android.gms.ads.APPLICATION_ID")?.trim().orEmpty()
            if (APP_ID_REGEX.matches(meta)) meta else ""
        }.getOrDefault("")
    }

    fun isAppConfigured(context: Context): Boolean = resolvedAppId(context).isNotEmpty()

    fun getPlacement(key: String): AdPlacement? = PLACEMENT_MAP[key]

    fun isPlacementConfigured(context: Context, key: String): Boolean {
        if (!isAppConfigured(context)) return false
        val p = PLACEMENT_MAP[key] ?: return false
        return p.enabled && UNIT_ID_REGEX.matches(p.unitId.trim())
    }
}
