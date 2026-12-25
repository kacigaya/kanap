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

rootProject.name = "kanap"

include(":app")
include(":tv")
include(":core")

includeBuild("kit") {
    dependencySubstitution {
        substitute(module("app.kit:theme")).using(project(":theme"))
        substitute(module("app.kit:ui")).using(project(":ui"))
        substitute(module("app.kit:update")).using(project(":update"))
    }
}
