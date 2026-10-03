plugins {
    id("java")
    id("application")
}

group = "net.kr1v"
version = "0.0.0"

repositories {
    mavenCentral()
}

val processingVersion = "4.5.3"
val joglVersion = "2.6.0"

dependencies {
    implementation("org.bytedeco:javacv-platform:1.5.14")
    implementation("org.processing:core:$processingVersion")

    runtimeOnly("org.jogamp.jogl:jogl:$joglVersion:natives-linux-amd64")
    runtimeOnly("org.jogamp.jogl:nativewindow:$joglVersion:natives-linux-amd64")
    runtimeOnly("org.jogamp.jogl:newt:$joglVersion:natives-linux-amd64")
    runtimeOnly("org.jogamp.gluegen:gluegen-rt:$joglVersion:natives-linux-amd64")
}

application {
    mainClass = "net.kr1v.shaders.Main"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}