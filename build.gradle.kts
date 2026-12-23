import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import net.ornithemc.ploceus.api.PloceusGradleExtensionApi

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.5.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("dev.kikugie.loom-back-compat")
    id("net.fabricmc.fabric-loom-remap") version "1.20-SNAPSHOT" apply false
    id("ploceus") version "1.20-SNAPSHOT" apply false
}

val isOrnithe = stonecutter.current.version == "1.8.9"

val modName = property("mod_name") as String
val modId = property("mod_id") as String
val modVersion = property("mod_version") as String
val modDescription = property("mod_description") as String
val modArchivesName = property("mod_archives_name") as String
val baseGroup = property("base_group") as String

val javaVersion = property("java_version") as String
val minecraftVersion = property("minecraft_version") as String
val fabricLoaderVersion = property("fabric_loader_version") as String
val fabricApiVersion = property("fabric_api_version") as String
val oslVersion = property("osl_version") as String

val oneconfigVersion = property("oneconfig_version") as String
val modMenuVersion = property("mod_menu_version") as String
val hypixelModApiVersion = property("hypixel_mod_api_version") as String

val apolloProtosVersion = project.property("apollo_protos_version") as String

val ploceus = if (isOrnithe) {
    pluginManager.apply("net.fabricmc.fabric-loom-remap")
    pluginManager.apply("ploceus")

    configurations.configureEach {
        exclude(group = "org.lwjgl.lwjgl")
    }

    extensions.getByType<PloceusGradleExtensionApi>().apply {
        setIntermediaryGeneration(2)
    }
} else {
    null
}

val archiveName = "$modArchivesName-$modVersion-${minecraftVersion}" + if (isOrnithe) "_ornithe" else "+_fabric"

base {
    archivesName.set(archiveName)
}

repositories {
    mavenCentral()
    google()

    maven("https://api.modrinth.com/maven")
    maven("https://repo.papermc.io/repository/maven-public/")

    maven("https://repo.polyfrost.org/releases")
    maven("https://repo.polyfrost.org/snapshots")

    maven("https://maven.terraformersmc.com/")
    maven("https://repo.hypixel.net/repository/Hypixel/")

    maven("https://maven.cloverclient.com/releases")

    maven("https://repo.lunarclient.dev")
}

loom {
    runConfigs.remove(runConfigs["server"])
}

val bundled: Configuration by configurations.creating
configurations.implementation { extendsFrom(bundled) }

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")

    if (isOrnithe) {
        implementation(kotlin("stdlib"))
        mappings(ploceus!!.mcpMappings("stable", "1.8.9", "22"))
        modImplementation("net.fabricmc:fabric-loader:$fabricLoaderVersion")
        ploceus.dependOsl(oslVersion)

        modImplementation("org.polyfrost.oneconfig:$minecraftVersion-ornithe:$oneconfigVersion")
        modImplementation("org.polyfrost:mod-api-fabric:$hypixelModApiVersion+build.2+mc$minecraftVersion")
        modImplementation("com.terraformersmc:modmenu:$modMenuVersion+mc$minecraftVersion")
    } else {
        implementation("net.fabricmc:fabric-loader:$fabricLoaderVersion")
        implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

        implementation("org.polyfrost.oneconfig:$minecraftVersion-fabric:$oneconfigVersion")
        implementation("net.hypixel:mod-api:${hypixelModApiVersion}")
        implementation("com.terraformersmc:modmenu:$modMenuVersion")
    }

    bundled("com.lunarclient:apollo-protos:$apolloProtosVersion")
}

tasks.processResources {
    val props = mutableMapOf(
        "mod_id" to modId,
        "mod_name" to modName,
        "mod_version" to modVersion,
        "mod_description" to modDescription,
        "mod_archives_name" to modArchivesName,
        "base_group" to baseGroup,

        "java_version" to javaVersion,
        "minecraft_version" to minecraftVersion,
        "fabric_loader_version" to fabricLoaderVersion,
        if (isOrnithe) "osl_version" to oslVersion else "fabric_api_version" to fabricApiVersion,

        "oneconfig_version" to oneconfigVersion,
        "mod_menu_version" to modMenuVersion,
        "hypixel_mod_api_version" to hypixelModApiVersion
    )

    inputs.properties(props)

    filesMatching(listOf("fabric.mod.json", "mixins.$modId.json")) {
        expand(props)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion.toInt())
}

java {
    withSourcesJar()

    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)

    toolchain {
        languageVersion.set(
            JavaLanguageVersion.of(javaVersion.toInt())
        )
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(javaVersion)
    }
}

tasks.jar {
    inputs.property("archivesName", base.archivesName)

    from("LICENSE") {
        rename("LICENSE", "LICENSE_$archiveName")
    }
}

dependencies {
    for (artifact in bundled.resolvedConfiguration.resolvedArtifacts) {
        include(artifact.moduleVersion.id.toString())
    }
}