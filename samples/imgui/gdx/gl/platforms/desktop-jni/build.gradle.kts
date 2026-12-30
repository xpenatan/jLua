plugins {
    id("java")
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))
sourceSets.main {
    java.srcDir("../../core/src/desktop/java")
}

val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean
val luaBinding = if (examplesUseMavenArtifacts) libs.jluaJni else project(":lua:bindings:jni")
val luaNatives = if (examplesUseMavenArtifacts) {
    dependencies.variantOf(libs.jluaJni) { classifier(rootProject.extra["desktopClassifier"] as String) }
} else {
    files(project(":lua:bindings:jni").tasks.named("jni_desktop_jar"))
}

dependencies {
    implementation(project(":samples:imgui:gdx:gl:core"))
    implementation(libs.gdxBackendLwjgl3)
    runtimeOnly(variantOf(libs.gdxPlatform) { classifier("natives-desktop") })
    runtimeOnly(luaBinding)
    runtimeOnly(luaNatives)
    runtimeOnly(libs.imguiJni)
    runtimeOnly(libs.imguiJniDesktop)
}

tasks.register<JavaExec>("lua_imgui_gdx_desktop_jni_run") {
    group = "samples"
    description = "Runs the jLua and ImGui sample with libGDX and JNI."
    mainClass.set("lua.sample.imgui.gdx.DesktopLauncher")
    classpath = sourceSets.main.get().runtimeClasspath
    systemProperty("jlua.sample.exitAfterFrames", providers.gradleProperty("jlua.sample.exitAfterFrames").getOrElse("0"))
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}
