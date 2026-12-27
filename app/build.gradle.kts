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

        manifestPlaceholders["appName"] = appName
        resValue("string", "app_name", appName)
        buildConfigField("String", "APP_URL", "\"$appUrl\"")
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