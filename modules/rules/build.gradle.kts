plugins {
    kotlin("jvm")
}

dependencies {
    implementation(project(":modules:model"))
    implementation(project(":modules:core"))
    
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
    
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.10.1")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.10.1")
}
