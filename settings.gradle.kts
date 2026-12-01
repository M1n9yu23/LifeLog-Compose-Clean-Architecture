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

include(":legacy:app")
include(":legacy:auth")
include(":legacy:core:common")
include(":legacy:core:data")
include(":legacy:core:designsystem")
include(":legacy:core:domain")
include(":legacy:core:model")
include(":legacy:core:testing")
include(":legacy:feature:calendar")
include(":legacy:feature:home")
include(":legacy:feature:memo")
include(":legacy:feature:mood")
include(":legacy:feature:photo")
include(":legacy:feature:settings")
include(":legacy:notifications")
include(":legacy:sync")
