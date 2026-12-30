import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.nativeplatform.platform.internal.DefaultNativePlatform

plugins {
    id("java")
}

val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean
val luaBinding = if (examplesUseMavenArtifacts) libs.jluaJni else project(":lua:bindings:jni")
val luaNatives = if (examplesUseMavenArtifacts) {
    dependencies.variantOf(libs.jluaJni) { classifier(rootProject.extra["desktopClassifier"] as String) }
} else {
    files(project(":lua:bindings:jni").tasks.named("jni_desktop_jar"))
}

dependencies {
    implementation(project(":samples:basic:gdx:gl:core"))
    implementation(libs.gdxBackendLwjgl3)
    implementation(variantOf(libs.gdxPlatform) { classifier("natives-desktop") })
    implementation(luaBinding)
    runtimeOnly(luaNatives)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val sampleMainClass = "lua.sample.gdx.gl.desktop.LuaGdxDesktopLauncher"

tasks.register("lua_gdx_desktop_jni_build") {
    group = "samples"
    description = "Builds the jLua libGDX OpenGL desktop JNI sample."
    dependsOn("classes")
}

tasks.register<JavaExec>("lua_gdx_desktop_jni_run") {
    group = "samples"
    description = "Runs the jLua libGDX OpenGL desktop JNI sample."
    dependsOn("lua_gdx_desktop_jni_build")
    mainClass.set(sampleMainClass)
    classpath = sourceSets["main"].runtimeClasspath
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
    systemProperty("jlua.sample.backend", "libGDX OpenGL JNI")
    forwardSampleProperty("jlua.sample.exitAfterFrames")
    forwardSampleProperty("jlua.sample.failFast")
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    if(DefaultNativePlatform.getCurrentOperatingSystem().isMacOsX) {
        jvmArgs("-XstartOnFirstThread")
    }
}

fun JavaExec.forwardSampleProperty(name: String) {
    val value = providers.gradleProperty(name).orNull ?: System.getProperty(name)
    value?.takeIf { it.isNotBlank() }?.let { systemProperty(name, it) }
}
