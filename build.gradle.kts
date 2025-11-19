plugins {
    kotlin("jvm") version "2.0.0"
    id("application")
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(22)   // Kotlin компилирует в JVM 22
}

tasks.withType<JavaCompile> {
    sourceCompatibility = "22"
    targetCompatibility = "22"
}


dependencies {
    val ktorVersion = "3.0.0"
    implementation("io.ktor:ktor-server-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-netty-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-websockets-jvm:$ktorVersion")
    implementation("io.ktor:ktor-serialization-jackson-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:$ktorVersion")
    implementation("ch.qos.logback:logback-classic:1.5.6")
    implementation("io.ktor:ktor-client-core:3.0.0")
    implementation("io.ktor:ktor-client-cio:3.0.0")
    implementation("io.ktor:ktor-client-content-negotiation:3.0.0")
    implementation("io.ktor:ktor-serialization-jackson:3.0.0")
    implementation("org.xerial:sqlite-jdbc:3.45.2.0")
}

application {
    mainClass.set("mcp.ServerKt")
}
