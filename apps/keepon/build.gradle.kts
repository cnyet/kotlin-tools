plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val versionProps = java.util.Properties().apply {
    file("version.properties").inputStream().use { load(it) }
}

android {
    namespace = "dev.yet.keepon"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.yet.keepon"
        minSdk = 29
        targetSdk = 34
        versionCode = versionProps.getProperty("VERSION_CODE").toInt()
        versionName = versionProps.getProperty("VERSION_NAME")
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
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
}
