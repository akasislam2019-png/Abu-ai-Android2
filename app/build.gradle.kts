import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

val admobPropsFile = rootProject.file("admob.properties")
val admobProps = Properties().apply {
    if (admobPropsFile.exists()) {
        admobPropsFile.inputStream().use { load(it) }
    }
}

fun readConfigProp(props: Properties, propKey: String, envKey: String): String {
    return (project.findProperty(propKey) as String?)
        ?: props.getProperty(propKey)
        ?: System.getenv(envKey)
        ?: ""
}

val admobAppId = readConfigProp(admobProps, "ADMOB_APP_ID", "ABU_ADMOB_APP_ID").trim()
val hasReleaseSigning =
    readConfigProp(keystoreProps, "storeFile", "ABU_STORE_FILE").isNotBlank() &&
    readConfigProp(keystoreProps, "storePassword", "ABU_STORE_PASSWORD").isNotBlank() &&
    readConfigProp(keystoreProps, "keyAlias", "ABU_KEY_ALIAS").isNotBlank() &&
    readConfigProp(keystoreProps, "keyPassword", "ABU_KEY_PASSWORD").isNotBlank()

android {
    namespace = "com.abuai.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.abuai.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "2.4.0"

        // Empty unless explicitly provided via admob.properties / ABU_ADMOB_APP_ID
        manifestPlaceholders["ADMOB_APP_ID"] = admobAppId
        buildConfigField("String", "ADMOB_APP_ID", "\"${admobAppId}\"")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(readConfigProp(keystoreProps, "storeFile", "ABU_STORE_FILE"))
                storePassword = readConfigProp(keystoreProps, "storePassword", "ABU_STORE_PASSWORD")
                keyAlias = readConfigProp(keystoreProps, "keyAlias", "ABU_KEY_ALIAS")
                keyPassword = readConfigProp(keystoreProps, "keyPassword", "ABU_KEY_PASSWORD")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.browser:browser:1.8.0")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
}
