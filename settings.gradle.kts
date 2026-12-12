pluginManagement {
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

rootProject.name = "KansoLauncher"
include(
    ":core:domain",
    ":core:system",
    ":core:data",
    ":core:designsystem",
    ":core:state",
    ":feature:home",
    ":feature:spotlight",
    ":feature:finder",
    ":feature:settings",
    ":feature:setup",
    ":app"
)
