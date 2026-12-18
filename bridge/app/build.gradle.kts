plugins { id("com.android.application") }

android {
    namespace = "com.hammad.rm12gamespacebridge"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hammad.rm12gamespacebridge"
        minSdk = 34
        targetSdk = 35
        versionCode = (System.getenv("VERSION_CODE") ?: "2").toInt()
        versionName = "1.0.1"
    }

    val keystorePath = System.getenv("BRIDGE_KEYSTORE")?.takeIf { it.isNotEmpty() }?.let { file(it) }
    signingConfigs {
        if (keystorePath != null && keystorePath.exists()) {
            create("release") {
                storeFile = keystorePath
                storePassword = System.getenv("BRIDGE_STORE_PASSWORD") ?: "bridge"
                keyAlias = System.getenv("BRIDGE_KEY_ALIAS") ?: "bridge"
                keyPassword = System.getenv("BRIDGE_KEY_PASSWORD") ?: "bridge"
            }
        }
    }
    val relSigning = if (keystorePath != null && keystorePath.exists()) {
        signingConfigs.getByName("release")
    } else {
        signingConfigs.getByName("debug")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = relSigning
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { buildConfig = true }
    lint { abortOnError = false }
    testOptions { unitTests { isIncludeAndroidResources = true } }
}

dependencies {
    compileOnly("de.robv.android.xposed:api:82")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("de.robv.android.xposed:api:82")
}
