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
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "MeshMessenger"
include(":app")
include(":core-network")
include(":core-mesh")
include(":core-crypto")
include(":core-database")
include(":feature-auth")
include(":feature-chat")

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
