plugins {
    id("java")
    alias(libs.plugins.libfdx)
}

val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean

val luaBinding = if (examplesUseMavenArtifacts) libs.jluaWeb else project(":lua:bindings:web")
val luaNatives = if (examplesUseMavenArtifacts) {
    dependencies.variantOf(libs.jluaWeb) { classifier("wasm-standalone") }
} else {
    files(project(":lua:bindings:web").tasks.named("web_wasm_jar"))
}

dependencies {
    implementation(libs.teavmJso)
    implementation(project(":samples:basic:fdx:core"))
    implementation(luaBinding)
    runtimeOnly(luaNatives)
    implementation(libs.libfdxBackendWeb)
    implementation(libs.libfdxGlWeb)
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

libfdx {
    js {
        mainClass.set("lua.sample.fdx.web.LuaFdxWebJsLauncher")
        htmlTitle.set("jLua Basic - libFDX WebGL JS")
        canvasId.set("libfdx-canvas")
        htmlWidth.set(0)
        htmlHeight.set(0)
        serverPort.set(8081)

        target("webgl") {
            buildDescription.set("Builds the jLua libFDX WebGL JavaScript sample.")
            runDescription.set("Builds and serves the jLua libFDX WebGL JavaScript sample.")
        }
    }
    wasm {
        mainClass.set("lua.sample.fdx.web.LuaFdxWebWasmLauncher")
        htmlTitle.set("jLua Basic - libFDX WebGL Wasm")
        canvasId.set("libfdx-canvas")
        htmlWidth.set(0)
        htmlHeight.set(0)
        serverPort.set(8082)
        target("webgl") {
            buildDescription.set("Builds the jLua libFDX WebGL Wasm sample.")
            runDescription.set("Builds and serves the jLua libFDX WebGL Wasm sample.")
        }
    }
}
