plugins {
    alias(libs.plugins.imguiFdx)
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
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
    implementation(project(":samples:imgui:fdx:core"))
    implementation(libs.imguiFdxBackendWeb)
    implementation(libs.imguiFdxGlWeb)
    implementation(libs.teavmJso)
    implementation(luaBinding)
    runtimeOnly(luaNatives)
    implementation(libs.imguiWeb)
    runtimeOnly(libs.imguiWebWasm)
}

libfdx {
    web {
        mainClass.set("lua.sample.imgui.fdx.WebLauncher")
        htmlTitle.set("jLua Signal Lab - libFDX")
        canvasId.set("libfdx-canvas")
        htmlWidth.set(0)
        htmlHeight.set(0)
        serverPort.set(8085)
    }
}
