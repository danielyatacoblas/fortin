plugins {
    alias(libs.plugins.fortin.android.library)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.core.testing"
}

dependencies {
    api(project(":core:model"))
    api(project(":core:data"))
    api(project(":core:security"))
    api(project(":core:ai"))
    api(libs.kotlinx.coroutines.test)
    api(libs.junit)
    api(libs.truth)
    api(libs.turbine)
}
