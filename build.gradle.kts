import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
	id("net.fabricmc.fabric-loom")
	`maven-publish`
	id("org.jetbrains.kotlin.jvm") version "2.4.21"
}

version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

repositories {
	maven("https://maven.notenoughupdates.org/releases/")
	exclusiveContent {
		forRepository { maven("https://api.modrinth.com/maven") }
		filter { includeGroup("maven.modrinth") }
	}
	exclusiveContent {
		forRepository { maven("https://keksuccino.github.io/maven/") }
		filter { includeGroup("de.keksuccino") }
	}
}

loom {
	splitEnvironmentSourceSets()

	mods {
		register("bobbamod") {
			sourceSet(sourceSets.main.get())
			sourceSet(sourceSets.getByName("client"))
		}
	}
}

dependencies {
	// To change the versions see the gradle.properties file
	minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")
	implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")

	// Fabric API. This is technically optional, but you probably want it anyway.
	implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
	implementation("net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}")

	val moulconfig = "org.notenoughupdates.moulconfig:${providers.gradleProperty("moulconfig_platform").get()}:${providers.gradleProperty("moulconfig_version").get()}"
	implementation(moulconfig)
	include(moulconfig)

	// Optional: random audio/video only works when players install WATERMeDIA themselves, so it
	// is never bundled. The dev client gets it (and its FFmpeg binaries mod) for testing.
	val watermedia = providers.gradleProperty("watermedia_version").get()
	compileOnly("maven.modrinth:watermedia:$watermedia")
	localRuntime("maven.modrinth:watermedia:$watermedia")
	localRuntime("maven.modrinth:watermedia-binaries:$watermedia")

	// Optional: Doomscroll needs MCEF, which downloads Chromium on its first launch, so players
	// opt in by installing it themselves. Not MCEF Modern: its Chromium can't play TikTok videos.
	val mcef = "de.keksuccino:mcef-fabric:${providers.gradleProperty("mcef_version").get()}"
	compileOnly(mcef)
	localRuntime(mcef)
}

tasks.processResources {
	val version = version
	inputs.property("version", version)

	filesMatching("fabric.mod.json") {
		expand("version" to version)
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.release = 25
}

kotlin {
	compilerOptions {
		jvmTarget = JvmTarget.JVM_25
	}
}

java {
	// Loom will automatically attach sourcesJar to a RemapSourcesJar task and to the "build" task
	// if it is present.
	// If you remove this line, sources will not be generated.
	withSourcesJar()

	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
	val projectName = project.name
	inputs.property("projectName", projectName)

	from("LICENSE") {
		rename { "${it}_$projectName" }
	}
}

// configure the maven publication
publishing {
	publications {
		register<MavenPublication>("mavenJava") {
			from(components["java"])
		}
	}

	// See https://docs.gradle.org/current/userguide/publishing_maven.html for information on how to set up publishing.
	repositories {
		// Add repositories to publish to here.
		// Notice: This block does NOT have the same function as the block in the top level.
		// The repositories here will be used for publishing your artifact, not for
		// retrieving dependencies.
	}
}
