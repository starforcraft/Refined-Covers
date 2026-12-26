plugins {
    id("com.refinedmods.refinedarchitect.common")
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
}

val modVersion = project.property("modVersion") as String

refinedarchitect {
    version = modVersion
    common()
}

base {
    archivesName.set("refinedcovers-common")
}

val minecraftVersion = project.property("minecraftVersion") as String
val refinedstorageVersion = project.property("refinedstorageVersion") as String
val jeiVersion = project.property("jeiVersion") as String

dependencies {
    api("com.refinedmods.refinedstorage:refinedstorage-common:$refinedstorageVersion")

    api("mezz.jei:jei-${minecraftVersion}-common-api:${jeiVersion}")
    api("mezz.jei:jei-${minecraftVersion}-common:${jeiVersion}")

    compileOnly("io.github.llamalad7:mixinextras-common:0.5.5")
}
