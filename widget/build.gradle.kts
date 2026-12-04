plugins {
    alias(libs.plugins.fortin.android.library)
    alias(libs.plugins.fortin.android.compose)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.widget"
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.kotlinx.coroutines.android)
}
