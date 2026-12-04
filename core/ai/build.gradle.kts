plugins {
    alias(libs.plugins.fortin.android.library)
    alias(libs.plugins.fortin.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.danielyatacoblas.fortin.core.ai"
    sourceSets {
        // The 200-case evaluation set is shared by JVM tests (rules) and device tests (Nano).
        getByName("test").resources.srcDir("src/eval")
        getByName("androidTest").assets.srcDir("src/eval")
    }
}

dependencies {
    api(project(":core:data"))
    implementation(libs.mlkit.genai.prompt)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    androidTestImplementation(project(":core:testing"))
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.truth)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}

// Print the evaluation report (accuracy / latency of the rules engine on the 200-case set).
tasks.withType<Test>().configureEach {
    testLogging { showStandardStreams = true }
}
