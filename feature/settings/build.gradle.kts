plugins {
    alias(libs.plugins.fortin.feature)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.feature.settings"
}

dependencies {
    implementation(project(":core:security"))
    implementation(project(":core:ai"))
    implementation(libs.androidx.activity.compose)
    testImplementation(project(":core:testing"))
}
