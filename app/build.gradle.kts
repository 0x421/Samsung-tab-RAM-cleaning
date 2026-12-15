plugins { id("com.android.application") }

android {
    namespace = "tr.derszili"
    compileSdk = 35

    defaultConfig {
        applicationId = "tr.derszili"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Sabit imza anahtarı: yeni sürümler eskisinin üzerine, program silinmeden kurulur.
    signingConfigs {
        create("sabit") {
            storeFile = file("derszili.keystore")
            storePassword = "android"
            keyAlias = "derszili"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("sabit")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
