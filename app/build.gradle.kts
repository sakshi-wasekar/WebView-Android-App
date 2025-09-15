plugins {
    id("com.android.application")
}

android {
    namespace = "com.trustsystems"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.trustsystems"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig =true // Enable BuildConfig feature
    }

    buildTypes {
        debug {
            isDebuggable = true
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    flavorDimensions += "content"

    productFlavors {
        create("pmegp_physical") {
            applicationId = "com.trustsystems"
            applicationIdSuffix = ".pmegp_physical"
            versionName = "1.0.0"
            versionCode = 1

            resValue("string", "app_name", "PMEGP - Physical")
            buildConfigField("String", "IP", "\"https://115.124.125.153/\"")
        }

        create("pmegp_loan") {
            applicationId = "com.trustsystems"
            applicationIdSuffix = ".pmegp_loan"
            versionName = "1.0.0"
            versionCode = 1

            resValue("string", "app_name", "PMEGP - Loan")
            buildConfigField("String", "IP", "\"https://115.124.125.153:8087/\"")
        }

        create("aradhnam") {
            applicationId = "com.trustsystems"
            applicationIdSuffix = ".aradhnam"
            versionName = "1.0.0"
            versionCode = 1

            resValue("string", "app_name", "Aaradhnam LOS")
            buildConfigField("String", "IP", "\"https://59.95.101.93:6161\"")
        }

        create("ondc") {
            applicationId = "com.trustsystems"
            applicationIdSuffix = ".ondc"
            versionName = "1.0.0"
            versionCode = 1

            resValue("string", "app_name", "Trusted Loan")
            buildConfigField("String", "IP", "\"https://4.247.173.231:8090\"")
        }

        create("trustily") {
            applicationId = "com.trustsystems"
            applicationIdSuffix = ".trustily"
            versionName = "1.0.0"
            versionCode = 1

            resValue("string", "app_name", "Trustily Loan")
            buildConfigField("String", "IP", "\"https://4.247.173.231:8090\"")
        }
    }
}

dependencies {
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.0")
    implementation ("com.squareup.okhttp3:okhttp:4.9.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}