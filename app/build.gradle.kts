plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "ru.superplushkin.sushishop"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "ru.superplushkin.sushishop"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.swiperefreshlayout)
    implementation(libs.coordinatorlayout)
    androidTestImplementation(libs.espresso.core)
    implementation(libs.dotsindicator)

    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.logging.interceptor)

    implementation(libs.picasso)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.security:security-identity-credential:1.0.0-alpha03")
}