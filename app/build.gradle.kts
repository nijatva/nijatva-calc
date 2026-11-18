plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.nijatva.calc"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.nijatva.calc"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        resourceConfigurations += listOf("en")
        // The engine is plain Kotlin and the UI is Compose: there is nothing to
        // configure here, and no test runner beyond JUnit for the engine.
    }

    // A debug-only key, committed on purpose: the APKs this project hands out are
    // debug builds, and a key that changes with every machine makes every install
    // an uninstall. It signs nothing that goes to a store, and the passwords are
    // not secrets. See README: signing keys for release builds stay out of git.
    signingConfigs {
        create("nijatva") {
            storeFile = rootProject.file("keystore/nijatva-debug.jks")
            storePassword = "nijatva"
            keyAlias = "nijatva"
            keyPassword = "nijatva"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("nijatva")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("nijatva")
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
    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources.excludes += setOf(
            "META-INF/*.kotlin_module",
            "META-INF/AL2.0",
            "META-INF/LGPL2.1",
            "DebugProbesKt.bin"
        )
    }

    lint {
        abortOnError = false
    }
}

dependencies {
    // Nijatva signature: the suite's shared Appearance + Developer screens.
    // Publish it once from nijatva-core: ./gradlew :signature:publishToMavenLocal
    implementation("com.nijatva:signature:1.0.0")

    // AndroidX and Compose. Deliberately no com.google.android.gms, no Firebase,
    // no Play Services, no analytics, no ads — and no INTERNET permission.
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    val compose = "1.7.5"
    implementation("androidx.compose.ui:ui:$compose")
    implementation("androidx.compose.ui:ui-graphics:$compose")
    implementation("androidx.compose.ui:ui-tooling-preview:$compose")
    implementation("androidx.compose.foundation:foundation:$compose")
    implementation("androidx.compose.material3:material3:1.3.1")

    debugImplementation("androidx.compose.ui:ui-tooling:$compose")

    testImplementation("junit:junit:4.13.2")
}
