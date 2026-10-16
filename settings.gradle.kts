pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
    
    plugins {
        kotlin("jvm") version "2.0.20"
        kotlin("plugin.serialization") version "2.0.20"
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "CodeInsight_Analyzer"

// Core modules
include(":modules:core")
include(":modules:model")
include(":modules:rules")
include(":modules:ai")
include(":modules:storage")
include(":modules:api")

// Shared utilities
include(":shared")

// Testing
include(":tests")
