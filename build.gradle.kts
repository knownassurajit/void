plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.knownassurajit.app.launcher.voidlauncher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.knownassurajit.app.launcher.voidlauncher"
        minSdk = 26
        targetSdk = 37

        // Keep local builds deterministic; CI adds its workflow run number for releases.
        val major = 0
        val minor = 0
        val patch = 0
        val build = 11

        val ciBuildNumber = project.providers.gradleProperty("ciBuildNumber").orNull?.let {
            it.toIntOrNull() ?: throw GradleException("ciBuildNumber must be an integer.")
        } ?: 0
        require(ciBuildNumber >= 0) { "ciBuildNumber must not be negative." }

        val baseVersionCode = major * 1_000_000 + minor * 10_000 + patch * 100 + build
        versionCode = baseVersionCode + ciBuildNumber
        versionName = "$major.$minor.$patch.$build"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Replaces the deprecated defaultConfig.resourceConfigurations (removed in a future AGP).
    androidResources {
        localeFilters += listOf("en", "ar", "de", "es-rES", "es-rUS", "fr", "he", "hr", "hu", "in", "it", "ja", "nl", "pl", "pt-rBR", "ru-rRU", "sv", "tr", "uk", "zh")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }


    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeCompiler {
        reportsDestination.set(layout.buildDirectory.dir("compose_compiler"))
        metricsDestination.set(layout.buildDirectory.dir("compose_compiler"))
    }

    lint {
        disable += listOf("FrequentlyChangingValue", "NullSafeMutableLiveData", "RememberInComposition", "AutoboxingStateCreation")
        abortOnError = true
        checkReleaseBuilds = false
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.process)
    implementation(libs.work.runtime.ktx)
    implementation(libs.material)

    // Compose BOM controls every other androidx.compose.* artifact's version.
    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))

    implementation(libs.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.compose.ui.text.google.fonts)
    implementation(libs.datastore.preferences)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.coil.compose)
    testImplementation(libs.room.testing)

    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.profileinstaller)

    // ML Kit GenAI — included in the single-variant OSS build.
    implementation(libs.mlkit.genai.summarization)
    implementation(libs.mlkit.genai.prompt)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
