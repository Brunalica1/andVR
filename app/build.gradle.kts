plugins {
    id("com.android.application")
}

android {
    namespace = "com.aether.vr"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aether.vr"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0-camera-6dof"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    packaging {
        resources.excludes += setOf("META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*")
    }
}

dependencies {
    // ARCore is optional: the shell remains usable on devices that are not ARCore-certified.
    implementation("com.google.ar:core:1.58.0")

    testImplementation("junit:junit:4.13.2")
}
