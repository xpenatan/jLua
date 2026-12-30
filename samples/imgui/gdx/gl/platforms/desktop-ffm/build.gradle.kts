plugins {
    id("java")
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))
sourceSets.main {
    java.srcDir("../../core/src/desktop/java")
}

val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean
val luaBinding = if (examplesUseMavenArtifacts) libs.jluaFfm else project(":lua:bindings:ffm")
val luaNatives = if (examplesUseMavenArtifacts) {
    dependencies.variantOf(libs.jluaFfm) { classifier(rootProject.extra["desktopClassifier"] as String) }
} else {
    files(project(":lua:bindings:ffm").tasks.named("ffm_desktop_jar"))
}

dependencies {
    implementation(project(":samples:imgui:gdx:gl:core"))
    implementation(libs.gdxBackendLwjgl3)
    runtimeOnly(variantOf(libs.gdxPlatform) { classifier("natives-desktop") })
    runtimeOnly(luaBinding)
    runtimeOnly(luaNatives)
    runtimeOnly(libs.imguiFfm)
    runtimeOnly(libs.imguiFfmDesktop)
}

tasks.register<JavaExec>("lua_imgui_gdx_desktop_ffm_run") {
    group = "samples"
    description = "Runs the jLua and ImGui sample with libGDX and FFM."
    mainClass.set("lua.sample.imgui.gdx.DesktopLauncher")
    classpath = sourceSets.main.get().runtimeClasspath
    systemProperty("jlua.sample.exitAfterFrames", providers.gradleProperty("jlua.sample.exitAfterFrames").getOrElse("0"))
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}
