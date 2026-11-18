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
        // The Nijatva signature kit (Appearance + Developer screens) is published
        // here by `./gradlew :signature:publishToMavenLocal` in nijatva-core.
        mavenLocal()
    }
}

rootProject.name = "Nijatva Calculator"
include(":app")
