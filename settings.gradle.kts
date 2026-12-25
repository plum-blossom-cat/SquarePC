// Square for Windows: the Android app's own Compose UI on Compose for Desktop.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        // NewPipeExtractor and Metrolist's fork publish nowhere else; narrowed
        // to those groups, as in the Android build.
        maven("https://jitpack.io") {
            content {
                includeGroupByRegex("com\\.github\\.TeamNewPipe.*")
                includeGroupByRegex("com\\.github\\.MetrolistGroup.*")
            }
        }
    }
}

rootProject.name = "SquareDesktop"
include(":desktop")
