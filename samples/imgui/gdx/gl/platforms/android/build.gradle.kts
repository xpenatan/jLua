abstract class StageGdxJniLibs : Sync() {
    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty
}

plugins {
    alias(libs.plugins.androidApplication)
}

group = "lua.sample.imgui.gdx"
val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean

val gdxNatives = configurations.create("gdxNatives") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

val stageGdxJniLibs = tasks.register<StageGdxJniLibs>("stageGdxJniLibs") {
    outputDirectory.set(layout.buildDirectory.dir("generated/gdxJniLibs"))
    fun includeAbi(abi: String) {
        from(gdxNatives.elements.map { files ->
            zipTree(files.single { it.asFile.name.endsWith("-natives-$abi.jar") }.asFile)
        }) {
            include("libgdx.so")
            into(abi)
        }
    }
    includeAbi("armeabi-v7a")
    includeAbi("arm64-v8a")
    includeAbi("x86")
    includeAbi("x86_64")
    into(outputDirectory)
}

if (examplesUseMavenArtifacts) {
    dependencies {
        implementation(libs.jluaJni)
        runtimeOnly(variantOf(libs.jluaJni) { classifier("android-arm64-v8a") })
        runtimeOnly(variantOf(libs.jluaJni) { classifier("android-armeabi-v7a") })
        runtimeOnly(variantOf(libs.jluaJni) { classifier("android-x86") })
        runtimeOnly(variantOf(libs.jluaJni) { classifier("android-x86_64") })
    }
} else {
    val jniClassifiers = project(":lua:bindings:jni").layout.buildDirectory.dir("classifiers")
    val androidAbi = providers.gradleProperty("androidAbi").getOrElse("*")
    val luaNatives = fileTree(jniClassifiers) {
        include("android-$androidAbi.jar")
    }.builtBy(project(":lua:builder").tasks.named("jni_android_release"))
    dependencies {
        implementation(project(":lua:bindings:jni")) {
            attributes {
                attribute(Attribute.of("com.github.xpenatan.jparser.target", String::class.java), "bindings")
            }
        }
        runtimeOnly(luaNatives)
    }
}

dependencies {
    implementation(project(":samples:imgui:gdx:gl:core"))
    implementation(libs.imguiAndroid)
    implementation(libs.gdxBackendAndroid)

    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-armeabi-v7a") })
    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-arm64-v8a") })
    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-x86") })
    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-x86_64") })
}

android {
    enableKotlin = false
    namespace = "lua.sample.imgui.gdx"
    compileSdk = 36
    sourceSets["main"].java.directories.add(rootProject.file("samples/imgui/shared/src/android/java").absolutePath)

    defaultConfig {
        applicationId = "lua.sample.imgui.gdx"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents {
    onVariants(selector().all()) { variant ->
        variant.sources.jniLibs?.addGeneratedSourceDirectory(
            stageGdxJniLibs,
            StageGdxJniLibs::outputDirectory
        )
    }
}
