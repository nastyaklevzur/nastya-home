plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Список и превью камер попадают в assets для работы без сети.
val bundledAssets = layout.buildDirectory.dir("generated/bundledAssets")
val syncBundledAssets by tasks.registering(Sync::class) {
    from(rootDir.resolve("cams.json"))
    from(rootDir.resolve("cams")) { into("cams") }
    into(bundledAssets)
}

android {
    namespace = "ru.nastya.home"
    compileSdk = 35

    defaultConfig {
        applicationId = "ru.nastya.home"
        minSdk = 28
        targetSdk = 35
        versionCode = 9
        versionName = "1.1"
        ndk { abiFilters += listOf("armeabi-v7a") }
        resourceConfigurations += listOf("ru")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets["main"].assets.srcDir(bundledAssets)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

tasks.named("preBuild") { dependsOn(syncBundledAssets) }

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.leanback:leanback:1.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("io.coil-kt:coil:2.7.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
}
