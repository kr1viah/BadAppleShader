plugins {
    id("java")
    id("application")
}

group = "net.kr1v"
version = "0.0.0"

repositories {
    mavenCentral()
}

val processingVersion = "4.5.8"
val joglVersion = "2.6.0"

dependencies {
    implementation("org.bytedeco:javacv-platform:1.5.14")
    implementation("org.processing:core:$processingVersion")

    implementation("org.jogamp.jogl:jogl-all:$joglVersion")
    implementation("org.jogamp.jogl:jogl:$joglVersion:natives-linux-amd64")
    implementation("org.jogamp.jogl:nativewindow:$joglVersion:natives-linux-amd64")
    implementation("org.jogamp.jogl:newt:$joglVersion:natives-linux-amd64")
    implementation("org.jogamp.gluegen:gluegen-rt:$joglVersion:natives-linux-amd64")
    implementation("org.jogamp.gluegen:gluegen-rt:$joglVersion")
}

application {
    mainClass = "net.kr1v.shaders.Main"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// i dont like gradle very much
val profiling = gradle.startParameter.taskNames.any {
    it == "profile" || it.endsWith(":profile")
}

tasks.named<JavaExec>("run") {
    if (profiling) {
        jvmArgs("-XX:StartFlightRecording=filename=build/profile.jfr,duration=420s")
    }
}

tasks.register("profile") {
    group = "application"
    description = "Run with JFR"

    dependsOn("run")
}