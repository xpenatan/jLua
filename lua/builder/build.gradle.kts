import com.github.xpenatan.jParser.builder.targets.SourceLanguage
import com.github.xpenatan.jParser.gradle.JParserTargets
import com.github.xpenatan.jParser.idl.IDLRenaming

plugins {
    alias(libs.plugins.jParser)
}

val luaSourceDirectory = project(":lua:download").layout.buildDirectory.dir("lua-source")
val luaSourcePath = luaSourceDirectory.get().asFile.absolutePath.replace('\\', '/')
val generatedRuntimeHelper = layout.buildDirectory.file("c++/src/runtime/RuntimeHelper.cpp")
    .get().asFile.absolutePath.replace('\\', '/')

jParser {
    libName.set("lua")
    modulePrefix.set("")
    modulePath.set(file("..").absolutePath)
    moduleBaseSuffix.set("base")
    moduleBuildSuffix.set("builder")
    moduleCoreSuffix.set("core")
    moduleJNISuffix.set("shared/jni")
    moduleFFMSuffix.set("desktop/ffm")
    moduleCSuffix.set("shared/c")
    moduleWebSuffix.set("web/wasm")
    packageName.set("lua")
    cppSourcePath.set(luaSourcePath)
    idlName.set("lua55")
    webModuleName.set("lua")

    sourceLanguage.set(SourceLanguage.C)
    cStandard.set("c17")
    jniCppStandard.set("c++17")
    ffmCppStandard.set("c++17")
    teaVMCCppStandard.set("c++17")
    webCppStandard.set("c++17")

    // jLua is a standalone Emscripten module consumed directly by libfdx.
    // Produce the standalone modularized main module consumed by libfdx.
    webMainModule.set(true)
    webForcedInclude(file("src/main/cpp/custom/LuaCustom.h"))

    idlRenaming(object : IDLRenaming {
        override fun getIDLMethodName(methodName: String): String {
            return methodName.removePrefix("x_")
        }
    })

    native {
        dependsOn(
            ":lua:download:lua_verify_source_version",
            "lua_verify_binding_surface",
        )

        includeDefaultSources.set(false)
        includeCustomSources.set(false)
        cppInclude("$luaSourcePath/*.c")
        cppExclude("$luaSourcePath/lua.c")
        cppExclude("$luaSourcePath/ltests.c")
        cppExclude("$luaSourcePath/onelua.c")

        val targets = listOf(
            JParserTargets.WEB_WASM,
            JParserTargets.WINDOWS64_JNI,
            JParserTargets.WINDOWS64_FFM,
            JParserTargets.WINDOWS64_TEAVM_C,
            JParserTargets.LINUX64_JNI,
            JParserTargets.LINUX64_FFM,
            JParserTargets.LINUX64_TEAVM_C,
            JParserTargets.MAC64_JNI,
            JParserTargets.MAC64_FFM,
            JParserTargets.MAC64_TEAVM_C,
            JParserTargets.MAC_ARM_JNI,
            JParserTargets.MAC_ARM_FFM,
            JParserTargets.MAC_ARM_TEAVM_C,
            JParserTargets.ANDROID_JNI,
        )
        targets.forEach { configuredTarget ->
            target(configuredTarget) {
                // Keep the C-only upstream sources in the static-library phase.
                // LuaCustom.h is compiled as part of the generated C++ glue.
                includeDefaultSources.set(false)
                includeCustomSources.set(false)
                if(configuredTarget == JParserTargets.WINDOWS64_JNI ||
                    configuredTarget == JParserTargets.WINDOWS64_FFM ||
                    configuredTarget == JParserTargets.WINDOWS64_TEAVM_C) {
                    compileFlag("/EHsc")
                }
                if(configuredTarget == JParserTargets.WINDOWS64_TEAVM_C) {
                    compileFlag("/MT")
                }
                if(configuredTarget == JParserTargets.WEB_WASM) {
                    // The standalone module owns the jParser runtime helpers used
                    // by WebIDL glue, so compile them in the C++ link phase.
                    linkerFlag(generatedRuntimeHelper)
                    // jParser exports dynamic-loader runtime helpers on web main
                    // modules. They are unused by standalone jLua, and current
                    // Emscripten does not provide their optional C entry points.
                    linkerFlag("-sERROR_ON_UNDEFINED_SYMBOLS=0")
                    linkerFlag("-sWARN_ON_UNDEFINED_SYMBOLS=0")
                }
            }
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.register<JavaExec>("lua_verify_binding_surface") {
    group = "verification"
    description = "Verifies that the Lua C++ wrapper matches lua55.idl"
    mainClass.set("BindingSurfaceVerifier")
    classpath = sourceSets["main"].runtimeClasspath
}
