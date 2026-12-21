import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Where the release key is and its passwords. Never in git. Without it, release builds are unsigned.
val signing = rootProject.file("keystore.properties").takeIf { it.exists() }
    ?.let { file -> Properties().apply { file.inputStream().use(::load) } }

android {
    namespace = "com.onionmessenger.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.onionmessenger.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 17
        versionName = "0.20.3-beta"
    }

    signingConfigs {
        if (signing != null) {
            create("release") {
                storeFile = file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("storePassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Besides the APK for every phone, one for arm64 alone, which is about half the size: IzzyOnDroid
    // keeps apps under about 30 MB. Same version and signature, so either can update the other.
    // Bundles for Google Play are split by Play itself, and the bundle task fails if this is on, so it is
    // off when the build makes a bundle: run assembleRelease and bundleRelease as two commands.
    splits {
        abi {
            isEnable = gradle.startParameter.taskNames.none { it.contains("bundle", ignoreCase = true) }
            reset()
            include("arm64-v8a")
            isUniversalApk = true
        }
    }

    // Android Studio adds a list of the libraries to the APK and the bundle, encrypted with a key that only
    // Google can read. Nobody else can check what it says, and F-Droid and IzzyOnDroid flag it.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // The language can be changed inside the app, so every install needs all of them.
    bundle.language.enableSplit = false

    packaging {
        // The tor executable must be extracted to nativeLibraryDir on install.
        jniLibs.useLegacyPackaging = true
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/versions/9/OSGI-INF/MANIFEST.MF",
        )
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.bouncycastle)
    implementation(libs.kmp.tor.runtime)
    implementation(libs.kmp.tor.service)
    implementation(libs.kmp.tor.resource.exec)
    implementation(libs.iptproxy)
    implementation(project(":i2p", "shadow"))
    implementation(libs.zxing.core)
    implementation(libs.zxing.embedded)
    implementation(libs.emoji2.bundled)
    implementation(libs.emoji2.picker)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.camerax.video)
    implementation(libs.media3.transformer)
    implementation(libs.media3.effect)
    implementation(libs.media3.common)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    // Desktop builds of tor, used only by the opt-in TorTransportLiveTest.
    testImplementation(libs.kmp.tor.resource.unit.test)
}

tasks.withType<Test>().configureEach {
    // ./gradlew test -PliveTor=true also runs the tests that join the real Tor network.
    systemProperty("liveTor", providers.gradleProperty("liveTor").getOrElse("false"))
    // The same for I2P, with -PliveI2p=true.
    systemProperty("liveI2p", providers.gradleProperty("liveI2p").getOrElse("false"))
    // Moat through meek, with -PliveMoat=<path of a lyrebird binary>, such as the one in Tor Browser.
    systemProperty("liveMoat", providers.gradleProperty("liveMoat").getOrElse(""))
}
