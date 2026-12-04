pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "fortin"

include(":app")
include(":core:model")
include(":core:data")
include(":core:security")
include(":core:ai")
include(":core:designsystem")
include(":feature:onboarding")
include(":feature:transactions")
include(":feature:insights")
include(":feature:hardware")
include(":feature:settings")
include(":widget")
include(":core:testing")
include(":benchmark")
