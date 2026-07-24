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

val currentOs = DefaultNativePlatform.getCurrentOperatingSystem()
val currentArch = DefaultNativePlatform.getCurrentArchitecture().name.lowercase()
val isX64 = currentArch == "x86-64" || currentArch == "x86_64" || currentArch == "amd64"
val isArm64 = currentArch == "aarch64" || currentArch == "arm64"
val hostNative = when {
    currentOs.isWindows && isX64 ->
        ":lua:builder:jParser_build_windows64_ffm" to file(windowsFile)
    currentOs.isLinux && isX64 ->
        ":lua:builder:jParser_build_linux64_ffm" to file(linuxFile)
    currentOs.isMacOsX && isX64 ->
        ":lua:builder:jParser_build_mac64_ffm" to file(macFile)
    currentOs.isMacOsX && isArm64 ->
        ":lua:builder:jParser_build_macArm_ffm" to file(macArmFile)
    else -> throw GradleException("Unsupported desktop FFM platform: ${currentOs.name} $currentArch")
}

tasks.jar {
    dependsOn(hostNative.first)
    from(windowsFile, linuxFile, macFile, macArmFile)
    doFirst {
        if(!hostNative.second.isFile) {
            throw GradleException("Missing jLua FFM native payload: ${hostNative.second.absolutePath}")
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
