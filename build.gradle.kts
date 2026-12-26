plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

version = "1.2.0"
group = "dev.kmokhov"

repositories {
    maven("https://maven.fabricmc.net/")
    mavenCentral()
    maven("https://api.modrinth.com/maven") {
        content { includeGroup("maven.modrinth") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:26.4.1")
    implementation("net.fabricmc:fabric-loader:0.20.1")

    // Compile-time only: mods this addon patches. Not bundled into the jar.
    // nBF8yX1c = iris-fabric-1.12.5+mc26.4.1, DjCTpnTQ = litematica-fabric-26.4.1-0.30.2,
    // yh6oUbFh = malilib-fabric-0.31.1 on Modrinth.
    compileOnly("maven.modrinth:iris:nBF8yX1c")
    compileOnly("maven.modrinth:litematica:DjCTpnTQ")
    compileOnly("maven.modrinth:malilib:yh6oUbFh")
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 25
}
