# Abu AI — Official Android Studio Project

Official Public App Name: **Abu AI** (`com.abuai.app`)

This directory contains the complete Google Play–ready Kotlin Android Studio project for **Abu AI**.

---

## 1. Key Modules Included
- `app/src/main/kotlin/com/abuai/app/Config.kt` — Central backend WebView URL (`PRODUCTION_WEB_URL`), bundled web fallback (`BUNDLED_WEB_FALLBACK_URL`), and trusted origin rules.
- `app/src/main/kotlin/com/abuai/app/AdMobConfig.kt` — **One central file** controlling the AdMob App ID and **30 named ad placements** across Banners (10), Interstitials (8), Rewarded Videos (6), App Open Ads (3), and Native Slots (3). All unit IDs are blank by default (safely disabled until you enter your real AdMob IDs).
- `app/src/main/kotlin/com/abuai/app/AdMobManager.kt` — Safe initialization, cooldown guards (90s interstitial cooldown, 4h app-open cooldown), verified `OnUserEarnedRewardListener` reward callbacks, and automatic retry on network recovery.
- `app/src/main/kotlin/com/abuai/app/SplashActivity.kt` — Branded splash screen (`Abu AI` + existing robot logo).
- `app/src/main/kotlin/com/abuai/app/MainActivity.kt` — Full WebView runtime with JavaScript, `localStorage`/DOM Storage, camera & file uploads, runtime permissions requested on demand, video/audio playback, `.webm`/`.png` downloads, Google Sign-In Custom Tabs support, back navigation, pull-to-refresh, and offline recovery.
- `app/src/main/assets/web/` — Pre-built static User Web App bundle (included inside `Abu-AI-Android-Project.zip`).

---

## 2. Before Publishing to Google Play
1. **Update Server URL (`Config.kt`)**:
   Set `PRODUCTION_WEB_URL` in `app/src/main/kotlin/com/abuai/app/Config.kt` to your deployed permanent HTTPS domain (ending in `/user.html`), and add that host to `TRUSTED_BRIDGE_HOSTS`.
2. **Configure Real Google AdMob IDs (Optional)**:
   - Copy `admob.properties.example` to `admob.properties` and set `ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY`.
   - Paste real Ad Unit IDs inside `app/src/main/kotlin/com/abuai/app/AdMobConfig.kt`.
3. **Create a Release Keystore (Never share passwords or commit `.jks`)**:
   ```bash
   keytool -genkey -v -keystore release-keystore.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias abu-ai-release
   ```
   Copy `keystore.properties.example` to `keystore.properties` and fill your keystore path, alias, and passwords locally.

---

## 3. Build Release APK & Google Play AAB
- **With Android Studio (PC)**:
  1. Open the `AbuAI-Android` folder in Android Studio.
  2. Sync Gradle and choose **Build -> Generate Signed Bundle / APK...**
  3. Build **Android App Bundle (.aab)** for Google Play Console and **APK** for direct device testing.
- **Without a PC (Using GitHub Actions on Android Phone)**:
  1. Upload this folder to a private GitHub repository.
  2. Add GitHub Secrets (`ABU_KEYSTORE_BASE64`, `ABU_STORE_PASSWORD`, `ABU_KEY_ALIAS`, `ABU_KEY_PASSWORD`) in repository settings.
  3. Open the **Actions** tab on your phone browser and run **Build Abu AI Android Release (APK & AAB)** to download signed `.apk` and `.aab` artifacts.
