import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Feature module = Android library + Compose + Hilt + the shared UI/domain modules. */
class FeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("fortin.android.library")
            pluginManager.apply("fortin.android.compose")
            pluginManager.apply("fortin.hilt")
            dependencies {
                add("implementation", project(":core:model"))
                add("implementation", project(":core:designsystem"))
                add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.lib("androidx-hilt-lifecycle-viewmodel-compose"))
                add("implementation", libs.lib("androidx-compose-material-icons"))
                add("implementation", libs.lib("kotlinx-coroutines-android"))
                add("androidTestImplementation", libs.lib("truth"))
            }
        }
    }
}
