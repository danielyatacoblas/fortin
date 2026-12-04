plugins {
    alias(libs.plugins.fortin.android.library)
    alias(libs.plugins.fortin.android.compose)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.core.designsystem"
}

dependencies {
    api(project(":core:model"))
    api(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.core.ktx)
}
