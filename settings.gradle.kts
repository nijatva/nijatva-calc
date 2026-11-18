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

// The suite's no-Play-Services guard. It is a Gradle plugin in its own repository,
// not on Maven Central yet, so it comes in as a build when the clone sits beside
// this one — which is how the suite is checked out. Without the sibling the guard
// is skipped rather than the build failing on a missing directory; CI always has it.
if (file("../no-gms-check").exists()) {
    includeBuild("../no-gms-check")
}
