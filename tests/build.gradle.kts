plugins {
    kotlin("jvm")
}

dependencies {
    implementation(project(":modules:core"))
    implementation(project(":modules:model"))
    implementation(project(":modules:rules"))
    implementation(project(":modules:ai"))
    implementation(project(":modules:storage"))
    implementation(project(":modules:api"))
    implementation(project(":shared"))

    // JUnit 5
    val junitVersion = "5.10.1"
    implementation("org.junit.jupiter:junit-jupiter-api:$junitVersion")
    implementation("org.junit.jupiter:junit-jupiter-params:$junitVersion")
    runtimeOnly("org.junit.jupiter:junit-jupiter-engine:$junitVersion")

    // Kotlin test
    implementation("org.jetbrains.kotlin:kotlin-test-junit5:1.9.22")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
}

// Use system Java (requires JAVA_HOME to be set to JDK 21+)
// Toolchain is disabled to use the locally installed JDK
// jvmToolchain(21)

tasks.test {
    useJUnitPlatform()
}
