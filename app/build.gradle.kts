import java.util.Properties

plugins {
    alias(libs.plugins.fortin.android.application)
    alias(libs.plugins.fortin.android.compose)
    alias(libs.plugins.fortin.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.danielyatacoblas.fortin"

    defaultConfig {
        applicationId = "io.github.danielyatacoblas.fortin"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        buildConfig = true
    }

    // Release signing: the upload key and its passwords live OUTSIDE the repo, in a properties file
    // (storeFile, storePassword, keyAlias, keyPassword). Path: `fortin.signingProperties` in
    // local.properties, or ~/.keystores/portafolio.properties. Without it (CI, forks) release is debug-signed.
    val releaseSigning = signingPropertiesFile()?.let { propsFile ->
        val props = Properties().apply { propsFile.inputStream().use { load(it) } }
        signingConfigs.create("upload") {
            storeFile = file(props.getProperty("storeFile"))
            storePassword = props.getProperty("storePassword")
            keyAlias = props.getProperty("keyAlias")
            keyPassword = props.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfig = releaseSigning ?: signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Release-like build signed with the debug key, only for Macrobenchmark / Baseline Profiles.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:security"))
    implementation(project(":core:ai"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:transactions"))
    implementation(project(":feature:insights"))
    implementation(project(":feature:hardware"))
    implementation(project(":feature:settings"))
    implementation(project(":widget"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
}

fun signingPropertiesFile(): File? {
    val local = Properties().apply {
        rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    }
    val path = local.getProperty("fortin.signingProperties")
        ?: "${System.getProperty("user.home")}/.keystores/portafolio.properties"
    return File(path).takeIf { it.isFile }
}
