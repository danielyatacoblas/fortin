plugins {
    alias(libs.plugins.fortin.feature)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.feature.onboarding"
}

dependencies {
    implementation(project(":core:security"))
    testImplementation(project(":core:testing"))
}
