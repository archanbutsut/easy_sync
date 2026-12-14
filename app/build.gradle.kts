plugins {
    id("com.android.application")
}

android {
    namespace = "com.easysync.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.easysync.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 9
        versionName = "1.5.0"
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.work:work-runtime:2.9.1")
    testImplementation("junit:junit:4.13.2")
}
