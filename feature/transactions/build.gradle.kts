plugins {
    alias(libs.plugins.fortin.feature)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.feature.transactions"
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:ai"))
    implementation(project(":core:security"))
    testImplementation(project(":core:testing"))
}
