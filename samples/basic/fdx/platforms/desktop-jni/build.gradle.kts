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
    implementation(project(":samples:basic:fdx:core"))
    implementation(luaBinding)
    runtimeOnly(luaNatives)
    implementation(libs.libfdxBackendDesktop)
    implementation(libs.libfdxDisplay)
    runtimeOnly(libs.libfdxGlDesktop)
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

val sampleMainClass = "lua.sample.fdx.desktop.LuaFdxDesktopLauncher"

tasks.register("lua_fdx_desktop_gl_jni_build") {
    group = "samples"
    description = "Builds the jLua libFDX OpenGL desktop JNI sample."
    dependsOn("classes")
}

tasks.register<JavaExec>("lua_fdx_desktop_gl_jni_run") {
    group = "samples"
    description = "Runs the jLua libFDX OpenGL desktop JNI sample."
    dependsOn("lua_fdx_desktop_gl_jni_build")
    mainClass.set(sampleMainClass)
    classpath = sourceSets["main"].runtimeClasspath
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
    systemProperty("jlua.sample.backend", "libFDX OpenGL JNI")
    forwardSampleProperty("jlua.sample.exitAfterFrames")
    forwardSampleProperty("jlua.sample.failFast")
    jvmArgs("-Dorg.lwjgl.system.stackSize=1048576")
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    if(DefaultNativePlatform.getCurrentOperatingSystem().isMacOsX) {
        jvmArgs("-XstartOnFirstThread")
    }
}

fun JavaExec.forwardSampleProperty(name: String) {
    val value = providers.gradleProperty(name).orNull ?: System.getProperty(name)
    value?.takeIf { it.isNotBlank() }?.let { systemProperty(name, it) }
}
