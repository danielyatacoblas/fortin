import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                compileSdk = FortinSdk.COMPILE
                defaultConfig {
                    minSdk = FortinSdk.MIN
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                compileOptions {
                    sourceCompatibility = JAVA_VERSION
                    targetCompatibility = JAVA_VERSION
                }
                testOptions {
                    unitTests.isIncludeAndroidResources = true
                    unitTests.isReturnDefaultValues = true
                    targetSdk = FortinSdk.TARGET
                }
                lint {
                    abortOnError = true
                    targetSdk = FortinSdk.TARGET
                }
            }
            configureKotlin()
            configureDetekt()
            addCommonTestDependencies()
        }
    }
}
