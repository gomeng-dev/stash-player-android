import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
    alias(libs.plugins.serialization)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) {
        file.inputStream().use(::load)
    }
}

fun localProperty(vararg names: String): String? = names.asSequence()
    .mapNotNull { name -> localProperties.getProperty(name)?.trim()?.takeIf { it.isNotBlank() } }
    .firstOrNull()

fun environmentVariable(name: String): String? = providers.environmentVariable(name).orNull
    ?.trim()
    ?.takeIf { it.isNotBlank() }

val releaseSigningKeystoreBase64 = environmentVariable("ANDROID_SIGNING_KEYSTORE_BASE64")
val releaseSigningStorePassword = environmentVariable("ANDROID_SIGNING_STORE_PASSWORD")
    ?: localProperty("ANDROID_SIGNING_STORE_PASSWORD", "android.signing.storePassword", "storePassword")
val releaseSigningKeyAlias = environmentVariable("ANDROID_SIGNING_KEY_ALIAS")
    ?: localProperty("ANDROID_SIGNING_KEY_ALIAS", "android.signing.keyAlias", "keyAlias")
val releaseSigningKeyPassword = environmentVariable("ANDROID_SIGNING_KEY_PASSWORD")
    ?: localProperty("ANDROID_SIGNING_KEY_PASSWORD", "android.signing.keyPassword", "keyPassword")
val localReleaseSigningKeystoreFile = localProperty("ANDROID_SIGNING_KEYSTORE_FILE", "android.signing.storeFile", "storeFile")
    ?.let { rootProject.file(it) }
    ?: rootProject.file("stash-player-release.jks")
val generatedReleaseSigningKeystoreFile = layout.buildDirectory.file("signing/release-keystore.jks").get().asFile
val releaseSigningKeystoreFile = if (releaseSigningKeystoreBase64 != null) {
    generatedReleaseSigningKeystoreFile
} else {
    localReleaseSigningKeystoreFile
}
val hasReleaseSigningKeystore = releaseSigningKeystoreBase64 != null || localReleaseSigningKeystoreFile.isFile
val hasReleaseSigningConfig = hasReleaseSigningKeystore &&
    listOf(
        releaseSigningStorePassword,
        releaseSigningKeyAlias,
        releaseSigningKeyPassword,
    ).all { !it.isNullOrBlank() }

if (releaseSigningKeystoreBase64 != null) {
    generatedReleaseSigningKeystoreFile.parentFile.mkdirs()
    generatedReleaseSigningKeystoreFile.writeBytes(Base64.getDecoder().decode(releaseSigningKeystoreBase64))
}

android {
    namespace = "gomeng.dev.stashplayer"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "gomeng.dev.stashplayer"
        minSdk = 29
        targetSdk = 37
        versionCode = 76
        versionName = "1.17.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        if (hasReleaseSigningConfig) {
            create("release") {
                storeFile = releaseSigningKeystoreFile
                storePassword = releaseSigningStorePassword
                keyAlias = releaseSigningKeyAlias
                keyPassword = releaseSigningKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            // Instrumentation can change the server and deletion preferences. Keep it off user installations.
            applicationIdSuffix = if (providers.gradleProperty("isolatedTests").orNull == "true") {
                ".uitest.debug"
            } else ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            if (hasReleaseSigningConfig) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // The app language can differ from the device language, including on offline servers.
    bundle { language { enableSplit = false } }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":design"))
    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))
    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.biometric)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.navigation)
    implementation(libs.coroutines)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.preview)
    implementation(libs.compose.icons)
    implementation(libs.navigation.runtime)
    implementation(libs.navigation.ui)
    implementation(libs.bundles.media3)
    implementation(libs.bundles.coil)
    implementation(libs.room.runtime)
    implementation(libs.sqlite.framework)
    ksp(libs.room.compiler)
    implementation(libs.datastore)
    implementation(libs.okhttp)
    implementation(libs.moshi)

    testImplementation(libs.junit)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.espresso)
    androidTestImplementation(libs.compose.tests)
    debugImplementation(libs.compose.tooling)
    debugImplementation(libs.compose.manifest)
}
