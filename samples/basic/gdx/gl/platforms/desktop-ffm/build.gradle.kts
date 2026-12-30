import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.nativeplatform.platform.internal.DefaultNativePlatform

plugins {
    id("java")
}

val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean
val luaBinding = if (examplesUseMavenArtifacts) libs.jluaFfm else project(":lua:bindings:ffm")
val luaNatives = if (examplesUseMavenArtifacts) {
    dependencies.variantOf(libs.jluaFfm) { classifier(rootProject.extra["desktopClassifier"] as String) }
} else {
    files(project(":lua:bindings:ffm").tasks.named("ffm_desktop_jar"))
}

dependencies {
    implementation(project(":samples:basic:gdx:gl:core"))
    implementation(libs.gdxBackendLwjgl3)
    implementation(variantOf(libs.gdxPlatform) { classifier("natives-desktop") })
    implementation(luaBinding)
    runtimeOnly(luaNatives)
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

val sampleMainClass = "lua.sample.gdx.gl.desktop.LuaGdxDesktopLauncher"

tasks.register("lua_gdx_desktop_ffm_build") {
    group = "samples"
    description = "Builds the jLua libGDX OpenGL desktop FFM sample."
    dependsOn("classes")
}

tasks.register<JavaExec>("lua_gdx_desktop_ffm_run") {
    group = "samples"
    description = "Runs the jLua libGDX OpenGL desktop FFM sample."
    dependsOn("lua_gdx_desktop_ffm_build")
    mainClass.set(sampleMainClass)
    classpath = sourceSets["main"].runtimeClasspath
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
    systemProperty("jlua.sample.backend", "libGDX OpenGL FFM")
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
