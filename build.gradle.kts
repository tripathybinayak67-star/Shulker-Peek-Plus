plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
    id("com.gradleup.shadow") version "9.2.2"
    java
}

val mod_version: String by project
val maven_group: String by project
val archives_base_name: String by project
val minecraft_version: String by project
val loader_version: String by project
val fabric_version: String by project
val modmenu_version: String by project
val jankson_version: String by project

version = mod_version
group = maven_group

base {
    archivesName.set(archives_base_name)
}

repositories {
    maven {
        name = "TerraformersMC"
        url = uri("https://maven.terraformersmc.com/releases")
    }
    maven {
        name = "Shedaniel"
        url = uri("https://maven.shedaniel.me")
    }
    mavenCentral()
}

val shade: Configuration by configurations.creating

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    implementation("net.fabricmc:fabric-loader:$loader_version")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabric_version")

    compileOnly("com.terraformersmc:modmenu:$modmenu_version") {
        exclude(group = "net.fabricmc.fabric-api")
    }

    implementation("com.google.code.findbugs:jsr305:3.0.2")
    implementation("org.jetbrains:annotations:23.0.0")

    implementation("blue.endless:jankson:$jankson_version")
    shade("blue.endless:jankson:$jankson_version")
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.processResources {
    inputs.property("version", project.version)

    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

tasks.shadowJar {
    configurations = listOf(shade)
    relocate("blue.endless.jankson", "com.shulkerpeekplus.shadowed.blue.endless.jankson")
    archiveClassifier.set("")
}

tasks.jar {
    archiveClassifier.set("dev")
    from("LICENSE") {
        rename { "${it}_ShulkerPeekPlus" }
    }
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
