plugins {
    kotlin("jvm") version "2.0.20" apply false
    kotlin("plugin.serialization") version "2.0.20" apply false
}

allprojects {
    group = "com.codeinsight.analyzer"
    version = "1.0.0"

    // Configure Java and Kotlin for consistent JVM target
    tasks.withType<JavaCompile>().configureEach {
        sourceCompatibility = "21"
        targetCompatibility = "21"
    }

    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        kotlinOptions {
            jvmTarget = "21"
            freeCompilerArgs += "-Xjdk-release=21"
        }
    }
}

// Configure repositories for all projects
allprojects {
    repositories {
        mavenCentral()
    }
}
