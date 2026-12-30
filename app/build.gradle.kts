plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.jessejesse.jessejesse"
    compileSdk = 35 // Simplified for stability

    defaultConfig {
        applicationId = "com.jessejesse.jessejesse"
        minSdk = 27
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Inject variables from gradle.properties
        val appName = project.findProperty("APP_NAME") as? String ?: "Jesse App"
        val appUrl = project.findProperty("APP_URL") as? String ?: "https://google.com"
        val rawBannerColor = (project.findProperty("APP_BANNER_COLOR") as? String)?.trim().orEmpty()
        val appBannerColor = if (rawBannerColor.isEmpty()) {
            "#6200EE"
        } else {
            val withHash = if (rawBannerColor.startsWith("#")) rawBannerColor else "#$rawBannerColor"
            val expanded = if (Regex("^#[0-9A-Fa-f]{3}$").matches(withHash)) {
                "#${withHash[1]}${withHash[1]}${withHash[2]}${withHash[2]}${withHash[3]}${withHash[3]}"
            } else {
                withHash
            }
            require(Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$").matches(expanded)) {
                "Invalid APP_BANNER_COLOR '$rawBannerColor'. Expected a hex color like #6200EE or #FF6200EE."
            }
            expanded
        }

        manifestPlaceholders["appName"] = appName
        resValue("string", "app_name", appName)
        resValue("color", "app_banner_color", appBannerColor)
        buildConfigField("String", "APP_URL", "\"$appUrl\"")
        buildConfigField("String", "APP_BANNER_COLOR", "\"$appBannerColor\"")
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}