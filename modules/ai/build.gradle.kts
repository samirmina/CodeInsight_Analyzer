plugins {
    kotlin("jvm")
}

dependencies {
    implementation(project(":modules:model"))

    // LangChain4j - Latest stable version (updated from 0.27.1)
    implementation("dev.langchain4j:langchain4j:0.35.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

    testImplementation("org.junit.jupiter:junit-jupiter-api:5.10.1")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.10.1")
}
