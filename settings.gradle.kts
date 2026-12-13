pluginManagement {
    repositories {
        maven {
            url = uri("https://maven.google.com")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

rootProject.name = "EpubReader"

include(":app")
include(":core")
include(":reader")
include(":library")
include(":settings")
include(":data")
include(":ui")