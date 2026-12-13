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

rootProject.name = "ParentGuard"

include(":shared")
project(":shared").projectDir = file("../frontend/shared")

include(":parent")
project(":parent").projectDir = file("parent")

include(":child")
project(":child").projectDir = file("child")
