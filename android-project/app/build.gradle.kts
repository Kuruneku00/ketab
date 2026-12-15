import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val releaseStorePath = System.getenv("KEYSTORE_PATH")
    ?: (project.findProperty("KEYSTORE_PATH") as String?)
val releaseStorePassword = System.getenv("KEYSTORE_PASSWORD")
    ?: (project.findProperty("KEYSTORE_PASSWORD") as String?)
val releaseKeyAlias = System.getenv("KEY_ALIAS")
    ?: (project.findProperty("KEY_ALIAS") as String?)
val releaseKeyPassword = System.getenv("KEY_PASSWORD")
    ?: (project.findProperty("KEY_PASSWORD") as String?)

val resolvedKeystoreFile = releaseStorePath
    ?.takeIf { it.isNotBlank() }
    ?.let { path ->
        val direct = File(path)
        if (direct.isAbsolute) direct else rootProject.file(path)
    }

val hasReleaseSigning = resolvedKeystoreFile?.isFile == true &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

val isReleaseTaskRequested = gradle.startParameter.taskNames.any { task ->
    task.contains("release", ignoreCase = true) ||
        task.equals("build", ignoreCase = true) ||
        task.endsWith(":build", ignoreCase = true)
}

if (isReleaseTaskRequested && !hasReleaseSigning) {
    throw GradleException(
        "Missing release signing credentials or keystore file. " +
            "Set KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD " +
            "(or configure GitHub Secrets KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD). " +
            "Debug signing fallback for release builds is intentionally disabled."
    )
}

val resolvedVersionCode = (System.getenv("APP_VERSION_CODE")
    ?: (project.findProperty("APP_VERSION_CODE") as String?))
    ?.toIntOrNull()
    ?: 1

val resolvedVersionName = (System.getenv("APP_VERSION_NAME")
    ?: (project.findProperty("APP_VERSION_NAME") as String?))
    ?.takeIf { it.isNotBlank() }
    ?: "1.0.0"

android {
    namespace = "com.ketabkhaneh.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ketabkhaneh.app"
        minSdk = 26
        targetSdk = 35
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        // Keep only supported app languages (English + Persian) to trim unused library locale resources
        resourceConfigurations += listOf("en", "fa")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = resolvedKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        checkReleaseBuilds = true
        abortOnError = true
        disable += setOf(
            "MissingTranslation",
            "ExtraTranslation",
            "GradleDependency",
            "NewerVersionAvailable"
        )
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/META-INF/*.version",
                "/META-INF/INDEX.LIST",
                "/META-INF/DEPENDENCIES",
                "/DebugProbesKt.bin"
            )
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)

    implementation(libs.coil.compose)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
