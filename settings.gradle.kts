pluginManagement {
	repositories {
		mavenCentral()
		gradlePluginPortal()

		maven("https://maven.kikugie.dev/releases")
		maven("https://maven.kikugie.dev/snapshots")

		maven("https://maven.fabricmc.net")
		maven("https://maven.ornithemc.net/releases")
		maven("https://maven.ornithemc.net/snapshots")

		maven("https://repo.polyfrost.org/releases")
		maven("https://repo.polyfrost.org/snapshots")
	}
}

plugins {
	id("dev.kikugie.stonecutter") version providers.gradleProperty("stonecutter_version")
	id("dev.kikugie.loom-back-compat") version providers.gradleProperty("stonecutter_loom_version")
}

stonecutter {
	create(rootProject) {
		version("1.8.9-ornithe", "1.8.9")
		version("26.3-fabric", "26.3")
		version("26.4-fabric", "26.4")
		vcsVersion = "1.8.9-ornithe"
	}
}

dependencyResolutionManagement {
	versionCatalogs {
		create("libs")
	}
}

rootProject.name = "HyInfo"