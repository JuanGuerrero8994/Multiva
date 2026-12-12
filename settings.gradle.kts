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
include(":app:base:designsystem", ":app:base:network", ":app:base:database")
include(
    ":app:feature:auth",
    ":app:feature:wallet",
    ":app:feature:transfer",
    ":app:feature:qr",
    ":app:feature:receipt",
)