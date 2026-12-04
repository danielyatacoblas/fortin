plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.detekt) apply false
}

// Optional: keep build outputs outside the project (e.g. away from a cloud-synced Desktop).
// Set `fortin.buildRoot=<absolute path>` in local.properties (not committed).
val localProps = java.util.Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
localProps.getProperty("fortin.buildRoot")?.let { root ->
    allprojects {
        layout.buildDirectory.set(file("$root/${path.replace(':', '/').ifEmpty { "/root" }}"))
    }
}
