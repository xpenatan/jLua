import org.gradle.api.GradleException
import org.gradle.nativeplatform.platform.internal.DefaultNativePlatform

plugins {
    id("java-library")
    id("maven-publish")
}

val moduleName = "lua-ffm"
val luaGenerationTask = ":lua:builder:jParser_generate"

val windowsFile = "$projectDir/../../builder/build/c++/libs/windows/vc/ffm/lua64.dll"
val linuxFile = "$projectDir/../../builder/build/c++/libs/linux/ffm/liblua64.so"
val macFile = "$projectDir/../../builder/build/c++/libs/mac/ffm/liblua64.dylib"
val macArmFile = "$projectDir/../../builder/build/c++/libs/mac/arm/ffm/libluaarm64.dylib"
val nativeFiles = listOf(windowsFile, linuxFile, macFile, macArmFile)

val currentOs = DefaultNativePlatform.getCurrentOperatingSystem()
val currentArch = DefaultNativePlatform.getCurrentArchitecture().name.lowercase()
val isX64 = currentArch == "x86-64" || currentArch == "x86_64" || currentArch == "amd64"
val isArm64 = currentArch == "aarch64" || currentArch == "arm64"
val hostNative = when {
    currentOs.isWindows && isX64 -> file(windowsFile)
    currentOs.isLinux && isX64 -> file(linuxFile)
    currentOs.isMacOsX && isX64 -> file(macFile)
    currentOs.isMacOsX && isArm64 -> file(macArmFile)
    else -> throw GradleException("Unsupported desktop FFM platform: ${currentOs.name} $currentArch")
}

tasks.jar {
    from(nativeFiles)
    doFirst {
        if(!hostNative.isFile) {
            throw GradleException("Missing jLua FFM native payload: ${hostNative.absolutePath}")
        }
    }
}

dependencies {
    api(libs.jParserLoaderCore)
    api(libs.jParserApiCore)
    api(libs.jParserRuntimeDesktopFfm)
    runtimeOnly(libs.bundles.jParserDesktopFfmNatives)
}

tasks.named("compileJava") {
    dependsOn(luaGenerationTask)
}

tasks.named("javadoc") {
    dependsOn(luaGenerationTask)
}

tasks.matching { it.name == "sourcesJar" }.configureEach {
    dependsOn(luaGenerationTask)
}

tasks.named("clean") {
    doFirst {
        val srcPath = "$projectDir/src/main/java"
        project.delete(files(srcPath))
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

java {
    withJavadocJar()
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = moduleName
            from(components["java"])
        }
    }
}
