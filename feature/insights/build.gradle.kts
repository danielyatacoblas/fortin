plugins {
    alias(libs.plugins.fortin.feature)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.feature.insights"
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:ai"))
    implementation(libs.vico.compose.m3)
    testImplementation(project(":core:testing"))
}
