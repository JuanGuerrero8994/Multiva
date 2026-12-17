rootProject.name = "Multiva"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":app:androidApp")
include(":app:shared")
include(":core")
include(":server")
include(":app:androidApp")
include(":app:shared")
include(":app:base:designsystem")
include(":app:base:network")
include(":app:feature:wallet")
include(":app:feature:transfer")
include(":app:feature:receipt")

 include(":app:feature:auth")
// descomentar cuando cada uno tenga su carpeta y su build.gradle.kts
// include(":app:base:database")
// include(":app:feature:qr")