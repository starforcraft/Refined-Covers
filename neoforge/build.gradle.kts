plugins {
    id("com.refinedmods.refinedarchitect.neoforge")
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
}

val modVersion = project.property("modVersion") as String

refinedarchitect {
    modId = "refinedcovers"
    version = modVersion
    neoForge()
    gameTests()
    dataGeneration(project(":common"))
}

base {
    archivesName.set("refinedcovers-neoforge")
}

val minecraftVersion = project.property("minecraftVersion") as String
val refinedstorageVersion = project.property("refinedstorageVersion") as String
val jeiVersion = project.property("jeiVersion") as String
val cabletiersVersion = project.property("cabletiersVersion") as String

val commonJava = configurations.named("commonJava")
val commonResources = configurations.named("commonResources")

dependencies {
    testCompileOnly(project(":common"))

    compileOnly(project(":common"))
    commonJava(project(path = ":common", configuration = "commonJava"))
    commonResources(project(path = ":common", configuration = "commonResources"))

    api("com.refinedmods.refinedstorage:refinedstorage-neoforge:$refinedstorageVersion")

    runtimeOnly("mezz.jei:jei-${minecraftVersion}-neoforge:${jeiVersion}")
    compileOnlyApi("mezz.jei:jei-${minecraftVersion}-common-api:${jeiVersion}")
    compileOnlyApi("mezz.jei:jei-${minecraftVersion}-neoforge-api:${jeiVersion}")

    implementation("maven.modrinth:cable-tiers:${cabletiersVersion}-neoforge")
}