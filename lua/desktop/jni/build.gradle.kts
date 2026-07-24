import org.gradle.api.GradleException
import org.gradle.nativeplatform.platform.internal.DefaultNativePlatform

plugins {
    id("java-library")
}

val moduleName = "lua-desktop-jni"

base {
    archivesName.set(moduleName)
}

val nativeRoot = file("$projectDir/../../builder/build/c++/libs")
val nativePaths = listOf(
    "$nativeRoot/windows/vc/jni/lua64.dll",
    "$nativeRoot/linux/jni/liblua64.so",
    "$nativeRoot/mac/jni/liblua64.dylib",
    "$nativeRoot/mac/arm/jni/libluaarm64.dylib"
)

val currentOs = DefaultNativePlatform.getCurrentOperatingSystem()
val currentArch = DefaultNativePlatform.getCurrentArchitecture().name.lowercase()
val isX64 = currentArch == "x86-64" || currentArch == "x86_64" || currentArch == "amd64"
val isArm64 = currentArch == "aarch64" || currentArch == "arm64"
val hostNative = when {
    currentOs.isWindows && isX64 ->
        ":lua:builder:jParser_build_windows64_jni" to file(nativePaths[0])
    currentOs.isLinux && isX64 ->
        ":lua:builder:jParser_build_linux64_jni" to file(nativePaths[1])
    currentOs.isMacOsX && isX64 ->
        ":lua:builder:jParser_build_mac64_jni" to file(nativePaths[2])
    currentOs.isMacOsX && isArm64 ->
        ":lua:builder:jParser_build_macArm_jni" to file(nativePaths[3])
    else -> throw GradleException("Unsupported desktop JNI platform: ${currentOs.name} $currentArch")
}

tasks.named<Jar>("jar") {
    dependsOn(hostNative.first)
    from(nativePaths)
    doFirst {
        if(!hostNative.second.isFile) {
            throw GradleException("Missing jLua JNI native payload: ${hostNative.second.absolutePath}")
        }
    }
}

dependencies {
    api(project(":lua:shared:jni"))

    runtimeOnly(libs.bundles.jParserDesktopJniNatives)
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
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
