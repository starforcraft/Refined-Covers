plugins {
    id("com.refinedmods.refinedarchitect.fabric")
}

repositories {
    maven {
        name = "Refined Storage"
        url = uri("https://maven.creeperhost.net")
        content {
            includeGroup("com.refinedmods.refinedstorage")
        }
    }
    maven {
        name = "JEI"
        url = uri("https://maven.blamejared.com/")
        content {
            includeGroup("mezz.jei")
            includeGroup("net.mezzdev.config")
        }
    }
    maven {
        name = "Modrinth"
        url = uri("https://api.modrinth.com/maven")
        content {
            includeGroup("maven.modrinth")
        }
    }
    maven {
        name = "Cloth Config"
        url = uri("https://maven.shedaniel.me/")
    }
    maven {
        name = "Mod Menu"
        url = uri("https://maven.terraformersmc.com/")
    }
}

val modVersion = project.property("modVersion") as String

refinedarchitect {
    modId = "refinedcovers"
    version = modVersion
    fabric()
}

base {
    archivesName.set("refinedcovers-fabric")
}

val minecraftVersion = project.property("minecraftVersion") as String
val refinedstorageVersion = project.property("refinedstorageVersion") as String
val jeiVersion = project.property("jeiVersion") as String
val cabletiersVersion = project.property("cabletiersVersion") as String

val commonJava = configurations.named("commonJava")
val commonResources = configurations.named("commonResources")

dependencies {
    compileOnly(project(":common"))
    commonJava(project(path = ":common", configuration = "commonJava"))
    commonResources(project(path = ":common", configuration = "commonResources"))

    api("com.refinedmods.refinedstorage:refinedstorage-fabric:$refinedstorageVersion")

    runtimeOnly("mezz.jei:jei-${minecraftVersion}-fabric:${jeiVersion}")
    compileOnlyApi("mezz.jei:jei-${minecraftVersion}-common-api:${jeiVersion}")
    compileOnlyApi("mezz.jei:jei-${minecraftVersion}-common:${jeiVersion}")
    compileOnlyApi("mezz.jei:jei-${minecraftVersion}-fabric-api:${jeiVersion}")

    implementation("maven.modrinth:cable-tiers:${cabletiersVersion}-fabric")
}
