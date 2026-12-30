import com.github.xpenatan.jparser.gradle.NativeProjectTask

plugins {
    alias(libs.plugins.jParser)
}

val luaSource = project(":lua:download").layout.buildDirectory.dir("lua-source")

jParser {
    shared {
        libName.set("lua")
        packageName.set("lua")
        facadeName.set("Lua")
        mavenGroup.set(libs.versions.jLuaGroup)
        apiArtifact.set("lua-core")
        idlFile.set(file("src/main/cpp/lua55.idl"))
        idlRenaming { name -> name.removePrefix("x_") }
        nativeHeader.set("LuaCustom.h")
        cppSourcePath("src/main/cpp/custom")
        baseSourceDir.set(file("../base/src/bindings/java"))
        cmake("-DLUA_SOURCE=${luaSource.get().asFile.invariantSeparatorsPath}")
        cmake("-DCMAKE_BUILD_TYPE=Release", "-DCMAKE_POSITION_INDEPENDENT_CODE=ON")
        android {
            architectures("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            androidNdkToolchain()
            cmake("-G", "Ninja", "-DANDROID_ABI=@ARCH@", "-DANDROID_PLATFORM=android-21")
        }
        web {
            emscriptenToolchain()
            cmake("-G", "Ninja")
        }
    }

    jni("release") {
        primaryArtifact()
        cmake("-DBUILD_SHARED_LIBS=ON")
        windows {}
        linux {}
        macos {}
        android {}
    }

    ffm("release") {
        primaryArtifact()
        cmake("-DBUILD_SHARED_LIBS=ON")
        windows {}
        linux {}
        macos {}
    }

    web("release") {
        primaryArtifact()
        cppFlags("-fexceptions")
        linkerFlags("-fexceptions", "--no-entry")
        linkerFlags("-sMODULARIZE=1", "-sEXPORT_NAME=jp_lua")
        linkerFlags("-sALLOW_MEMORY_GROWTH=1", "-sALLOW_TABLE_GROWTH=1")
        linkerFlags("-sEXPORTED_RUNTIME_METHODS=HEAP8,UTF8ToString,addFunction,removeFunction")
    }
}

tasks.register<JavaExec>("lua_verify_binding_surface") {
    group = "verification"
    description = "Verifies that the Lua C++ wrapper matches lua55.idl"
    mainClass.set("BindingSurfaceVerifier")
    classpath = sourceSets["main"].runtimeClasspath
}

tasks.withType<NativeProjectTask>().configureEach {
    dependsOn(":lua:download:lua_verify_source_version", "lua_verify_binding_surface")
    inputs.dir(luaSource)
}

// The local runtime includes the host native. Publish the portable Java variant
// so the separately attached classifier JARs appear only once.
fun publishBinding(bridge: String) {
    val binding = project(":lua:bindings:$bridge")
    val java = binding.components["java"] as AdhocComponentWithVariants
    java.withVariantsFromConfiguration(binding.configurations["runtimeElements"]) { skip() }
    java.addVariantsFromConfiguration(binding.configurations["${bridge}RuntimeElements"]) {
        mapToMavenScope("runtime")
    }
}

afterEvaluate {
    publishBinding("jni")
    publishBinding("ffm")
}
