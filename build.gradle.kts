plugins {
    id("java")
}

group = "com.emuyx.geyserrefine"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
    withSourcesJar()
}

repositories {
    // Geyser and the Cloudburst fastutil modules are published on OpenCollab.
    maven("https://repo.opencollab.dev/main/")
    maven("https://repo.opencollab.dev/maven-snapshots/")
    mavenCentral()
    // Fallback for local Geyser builds; not required for a normal checkout.
    mavenLocal()
}

dependencies {
    // Geyser and everything it already provides at runtime. Never bundled.
    compileOnly("org.geysermc.geyser:core:2.12.2-SNAPSHOT")

    // Geyser declares its fastutil modules at runtime scope, so they are not on the
    // compile-only classpath automatically.
    compileOnly("org.cloudburstmc.fastutil.maps:int-object-maps:8.5.15-SNAPSHOT")
    compileOnly("org.cloudburstmc.fastutil.maps:object-object-maps:8.5.15-SNAPSHOT")

    // Geyser excludes the RakNet transport from its compile dependencies (it is runtime scope),
    // but the NetEase listener uses the RakNet channel/bootstrap classes directly.
    // Keep this version in sync with Geyser's gradle/libs.versions.toml "network" entry.
    compileOnly("org.cloudburstmc.netty:netty-transport-raknet:2.0.0.CR6-20261203.181844-28")

    // Optional NetEase name transliteration (Chinese -> pinyin). Bundled into the
    // extension jar so no extra file has to be installed.
    implementation("com.belerweb:pinyin4j:2.5.1")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    filesMatching("extension.yml") {
        expand("version" to project.version)
    }
}

tasks.jar {
    archiveFileName = "GeyserRefine.jar"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    manifest {
        attributes(
            "Implementation-Title" to "GeyserRefine",
            "Implementation-Version" to project.version,
            "Implementation-Vendor" to "GeyserRefine contributors",
            "Implementation-License" to "MIT"
        )
    }

    // Bundle only the optional transliteration library.
    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.startsWith("pinyin4j") }
            .map { zipTree(it) }
    }) {
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    }

    // Keep license information inside the distributed jar.
    from(rootProject.file("LICENSE")) {
        into("META-INF")
    }
    from(rootProject.file("THIRD_PARTY_NOTICES.md")) {
        into("META-INF")
    }
    from(rootProject.file("THIRD_PARTY_NOTICES.en.md")) {
        into("META-INF")
    }
}

// Standalone Bedrock combat resource pack (Java-like hand animations, full attack
// indicator UI and Java combat sounds). Kept outside src/main/resources so it is
// never bundled into GeyserRefine.jar; players install the resulting .mcpack as a
// normal server resource pack.
val combatResourcePack by tasks.registering(Zip::class) {
    group = "build"
    description = "Builds the standalone GeyserRefine Combat resource pack (international)."
    archiveFileName.set("GeyserRefineCombatPack.mcpack")
    destinationDirectory.set(layout.buildDirectory.dir("resourcepacks"))
    from(rootProject.file("resourcepack"))
}

// NetEase-specific branch of the combat resource pack (Bedrock 1.21.93 / 1.21.124 / 1.21.130).
val combatResourcePackNetease by tasks.registering(Zip::class) {
    group = "build"
    description = "Builds the standalone GeyserRefine Combat resource pack (NetEase)."
    archiveFileName.set("GeyserRefineCombatPack-Netease.mcpack")
    destinationDirectory.set(layout.buildDirectory.dir("resourcepacks"))
    from(rootProject.file("resourcepack-netease"))
}

tasks.build {
    dependsOn(tasks.jar, combatResourcePack, combatResourcePackNetease)
}
