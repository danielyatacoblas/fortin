import java.util.Properties

plugins {
    `kotlin-dsl`
}

group = "io.github.danielyatacoblas.fortin.buildlogic"

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
    compileOnly(libs.detekt.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "fortin.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "fortin.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "fortin.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("hilt") {
            id = "fortin.hilt"
            implementationClass = "HiltConventionPlugin"
        }
        register("jvmLibrary") {
            id = "fortin.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
        register("feature") {
            id = "fortin.feature"
            implementationClass = "FeatureConventionPlugin"
        }
    }
}

// Same optional relocation as the main build (see root build.gradle.kts): `fortin.buildRoot`.
val localProps = Properties().apply {
    rootDir.resolve("../local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
localProps.getProperty("fortin.buildRoot")?.let { root ->
    layout.buildDirectory.set(file("$root/build-logic/convention"))
}
