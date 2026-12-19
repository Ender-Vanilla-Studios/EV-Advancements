plugins {
    kotlin("jvm") version "2.5.0"
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:1.20.1-R0.1-SNAPSHOT")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")

    // MirikAPI (JitPack): работа с .yml, логгер, BStats
    implementation("com.github.Mirik9724:MirikAPI:v0.1.5.10") {
        exclude(group = "org.bstats", module = "bstats-bungeecord")
        exclude(group = "org.bstats", module = "bstats-velocity")
    }

    // Brewery: алкоголь и опьянение (сам плагин ставится на сервер)
    compileOnly("com.github.DieReicheErethons:Brewery:3.1.1")

    // Тесты логики работают без Minecraft-сервера
    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    // Сборка на JDK 25, но байткод 17 — чтобы плагин грузился на Java 17+ сервере
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

// Языковые файлы ресурспака едут внутрь jar и распаковываются при старте плагина
sourceSets["main"].resources.srcDir("resourcepack")

/** Готовый ресурспак с переводами ачивок — его раздают игрокам. */
val resourcePack by tasks.registering(Zip::class) {
    archiveFileName.set("EV-Advancements-ResourcePack.zip")
    destinationDirectory.set(layout.buildDirectory.dir("libs"))
    from("resourcepack")
}

tasks {
    build {
        dependsOn(shadowJar, resourcePack)
    }

    processResources {
        val props = mapOf("version" to version, "description" to project.description)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    shadowJar {
        archiveClassifier.set("")
        archiveBaseName.set("EV-Advancements")
        // Изолируем библиотеки от серверных, чтобы не конфликтовать с Paper/Spigot
        relocate("org.yaml.snakeyaml", "net.Mirik9724.EVAdvancements.libs.snakeyaml")
        relocate("org.bstats", "net.Mirik9724.EVAdvancements.libs.bstats")
    }

    test {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
        }
    }
}
