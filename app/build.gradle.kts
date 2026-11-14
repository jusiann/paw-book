import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Supabase adresi ve publishable key local.properties'ten okunur, repoya girmez
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists())
        file.inputStream().use { load(it) }
}

android {
    namespace = "com.jusiann.pawbook"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.jusiann.pawbook"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", "\"${localProps.getProperty("supabase.url", "")}\"")
        buildConfigField("String", "SUPABASE_KEY", "\"${localProps.getProperty("supabase.key", "")}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
