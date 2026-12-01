pluginManagement {
    includeBuild("build-logic")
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
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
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

rootProject.name = "LifeLog"

include(":app")
include(":core:camera")
include(":core:domain")
include(":core:designsystem")
include(":core:presentation")
include(":feature:auth:api")
include(":feature:auth:impl:data")
include(":feature:journal:api")
include(":feature:journal:impl:domain")
include(":feature:journal:impl:data")
include(":feature:journal:impl:presentation")
include(":feature:reminder:api")
include(":feature:reminder:impl:data")
include(":feature:settings:api")
include(":feature:settings:impl:domain")
include(":feature:settings:impl:data")
include(":feature:settings:impl:presentation")
