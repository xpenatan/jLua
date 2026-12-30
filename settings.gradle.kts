pluginManagement {
    repositories {
        maven("https://central.sonatype.com/repository/maven-snapshots/")
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "jLua"

val checkoutCommit = providers.exec {
    workingDir(rootDir)
    commandLine("git", "rev-parse", "--verify", "HEAD")
}.standardOutput.asText
val commit = providers.environmentVariable("GITHUB_SHA").orElse(checkoutCommit).get().trim()
val snapshot = "${commit.take(7)}-SNAPSHOT"

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            version("jLuaSnapshot", snapshot)
            version("jLuaSamplesMavenVersion", providers.gradleProperty("jLuaSamplesMavenVersion").getOrElse(snapshot))
        }
    }
}

// Core
include(":lua:builder")
include(":lua:download")
include(":lua:base")
include(":lua:core")
include(":lua:bindings:jni")
include(":lua:bindings:ffm")
include(":lua:bindings:web")

// Extensions
include(":extensions:lua-ext")

// Samples
include(":samples:basic:shared")
include(":samples:basic:fdx:core")
include(":samples:basic:fdx:platforms:desktop-jni")
include(":samples:basic:fdx:platforms:desktop-ffm")
include(":samples:basic:fdx:platforms:web")
include(":samples:basic:fdx:platforms:android")
include(":samples:basic:gdx:gl:core")
include(":samples:basic:gdx:gl:platforms:desktop-jni")
include(":samples:basic:gdx:gl:platforms:desktop-ffm")
include(":samples:basic:gdx:gl:platforms:web")
include(":samples:basic:gdx:gl:platforms:android")

include(":samples:imgui:shared")
include(":samples:imgui:fdx:core")
include(":samples:imgui:fdx:platforms:desktop-jni")
include(":samples:imgui:fdx:platforms:desktop-ffm")
include(":samples:imgui:fdx:platforms:android")
include(":samples:imgui:fdx:platforms:web")
include(":samples:imgui:gdx:gl:core")
include(":samples:imgui:gdx:gl:platforms:desktop-jni")
include(":samples:imgui:gdx:gl:platforms:desktop-ffm")
include(":samples:imgui:gdx:gl:platforms:android")
include(":samples:imgui:gdx:gl:platforms:web")

if (providers.gradleProperty("useLocalJParser").orNull.toBoolean()) {
    val jParserCheckout = file(providers.gradleProperty("jParserPath").getOrElse("../jParser"))
    require(jParserCheckout.resolve("settings.gradle.kts").isFile) { "Missing jParser checkout at $jParserCheckout" }
    includeBuild(jParserCheckout) {
        dependencySubstitution {
            val group = "com.github.xpenatan.jParser"
            substitute(module("$group:$group.gradle.plugin")).using(project(":gradle-plugin"))
            substitute(module("$group:api-core")).using(project(":jParser:api:api-core"))
            substitute(module("$group:loader-core")).using(project(":jParser:loader:loader-core"))
            substitute(module("$group:loader-web")).using(project(":jParser:loader:loader-web"))
            substitute(module("$group:jvm")).using(project(":jParser:runtime:core"))
        }
    }
}
