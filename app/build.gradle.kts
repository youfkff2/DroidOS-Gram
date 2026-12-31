plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.droidosgram.app"
    compileSdk = 37
    compileSdkMinor = 1
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.droidosgram.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0-alpha.1"

        val apiId = (providers.gradleProperty("TELEGRAM_API_ID").orNull
            ?: providers.environmentVariable("TELEGRAM_API_ID").orNull
            ?: "0").trim()
        val apiHash = (providers.gradleProperty("TELEGRAM_API_HASH").orNull
            ?: providers.environmentVariable("TELEGRAM_API_HASH").orNull
            ?: "").trim()
        buildConfigField("int", "TELEGRAM_API_ID", apiId.ifEmpty { "0" })
        buildConfigField("String", "TELEGRAM_API_HASH", "\"${apiHash.replace("\"", "\\\"")}\"")
        buildConfigField("String", "APP_VERSION_NAME", "\"${versionName}\"")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    implementation(libs.tdl.coroutines.android)
    implementation(libs.lottie.compose)
    implementation(libs.alpha.video) {
        // Only local sticker/custom-emoji files are played; URL streaming is handled by TDLib.
        exclude(group = "dev.mediacache", module = "range-source")
    }
    implementation(libs.alpha.video.vpx)
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.haze.blur.materials)
    implementation(libs.haze.glass)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
