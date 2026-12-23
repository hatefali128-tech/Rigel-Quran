plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "ir.fena.rigel_quran"
    compileSdk = 36

    defaultConfig {
        applicationId = "ir.fena.rigel_quran"
        minSdk = 24
        targetSdk = 36
        versionCode = 10400
        versionName = "1.4.0"

    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.leanback)
    implementation(libs.glide)
}
// ===== Custom APK output name: Rigel Quran-<variant>-<version>.apk =====
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val vn = runCatching { output.versionName?.orNull }.getOrNull() ?: "1.0"
            (output as? com.android.build.api.variant.impl.VariantOutputImpl)
                ?.outputFileName
                ?.set("Rigel-Quran-${variant.name}-$vn.apk")
        }
    }
}
