plugins {
    kotlin("jvm")
}

dependencies {
    implementation(project(":modules:model"))
    implementation(project(":shared"))
    
    implementation("com.github.javaparser:javaparser-core:3.25.8")
    
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.10.1")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.10.1")
}
