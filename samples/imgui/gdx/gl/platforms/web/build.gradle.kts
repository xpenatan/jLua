plugins {
    alias(libs.plugins.gdxTeaVM)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = sourceCompatibility
}

val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean
val luaBinding = if (examplesUseMavenArtifacts) libs.jluaWeb else project(":lua:bindings:web")
val luaNatives = if (examplesUseMavenArtifacts) {
    dependencies.variantOf(libs.jluaWeb) { classifier("wasm-standalone") }
} else {
    files(project(":lua:bindings:web").tasks.named("web_wasm_jar"))
}

dependencies {
    implementation(project(":samples:imgui:gdx:gl:core"))
    implementation(luaBinding)
    runtimeOnly(luaNatives)
    implementation(libs.imguiWeb)
    runtimeOnly(libs.imguiWebWasm)
}

gdxTeaVM {
    wasm {
        mainClass.set("lua.sample.imgui.gdx.WebLauncher")
        htmlTitle.set("jLua Signal Lab - libGDX")
        htmlWidth.set(0)
        htmlHeight.set(0)
        serverPort.set(8086)
        processMemory.set(2048)
        strict.set(false)
    }
}
