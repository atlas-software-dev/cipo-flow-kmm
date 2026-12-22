pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        mavenLocal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        mavenLocal()
    }
}

rootProject.name = "cipoflow"
include(":cipoflow-core")
include(":cipoflow-compose")
include(":composeApp")
include(":androidApp")