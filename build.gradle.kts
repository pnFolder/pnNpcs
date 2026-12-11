import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.5.0"
    id("com.gradleup.shadow") version "9.6.1"
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.codemc.io/repository/maven-releases/")
}

dependencies {
    // Нижняя граница версий: всё, что есть в 1.16.5, есть и в новых.
    compileOnly("com.destroystokyo.paper:paper-api:1.16.5-R0.1-SNAPSHOT")
    compileOnly("io.github.pnfolder:pnlibrary-api:0.1.0-dev.14")
    compileOnly("io.github.pnfolder:pnlibrary-bukkit-api:0.1.0-dev.14")
    compileOnly("io.github.pnfolder:pnlibrary-kotlin:0.1.0-dev.14")
    // Публичный API для других плагинов: пишется на Java и лежит внутри нашего jar.
    implementation(project(":api"))
    // Пакеты. Сам PacketEvents стоит на сервере отдельным плагином, поэтому compileOnly.
    compileOnly("com.github.retrooper:packetevents-spigot:2.12.1")
    // Загрузчик: ставит pnLibrary на сервер, если её нет. Лежит внутри нашего jar.
    implementation("io.github.pnfolder:pnlibrary-bootstrap-bukkit:0.1.0-dev.14")
    implementation("org.jetbrains.kotlin:kotlin-stdlib")
}

kotlin {
    // Компилируем с новой JDK, но байткод Java 8, иначе jar не запустится на 1.16.5.
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

tasks {
    withType<JavaCompile>().configureEach {
        options.release.set(8)
    }

    shadowJar {
        archiveClassifier.set("")
        // Свой stdlib внутри jar, иначе он конфликтует со stdlib других плагинов.
        relocate("kotlin", "dev.inventorytype.pnNpcs.libs.kotlin")
        // Загрузчик переносим в свой пакет, чтобы не пересечься с загрузчиками других плагинов.
        relocate("com.google.gson", "dev.inventorytype.pnNpcs.libs.gson")
        relocate("org.pnfolder.pnlibrary.bootstrap", "dev.inventorytype.pnNpcs.libs.pnbootstrap")
        relocate("org.pnfolder.pnlibrary.bukkit.bootstrap", "dev.inventorytype.pnNpcs.libs.pnbootstrap.bukkit")
        relocate("org.pnfolder.pnlibrary.console", "dev.inventorytype.pnNpcs.libs.pnbootstrap.console")
        mergeServiceFiles()
    }

    jar {
        archiveClassifier.set("plain")
    }

    build {
        dependsOn(shadowJar)
    }

    runServer {
        // Версия сервера для проверки. Меняй, чтобы прогнать плагин на разных версиях.
        minecraftVersion("1.21.11")
        jvmArgs("-Xms2G", "-Xmx2G")
        // Порт 25565 занят другим сервером, поэтому тестовый запускаем на другом.
        args("--port", "25566")
        // PacketEvents обязателен (depend в plugin.yml), скачиваем его на тестовый сервер сами.
        downloadPlugins {
            modrinth("packetevents", "2.12.1+spigot")
        }
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
