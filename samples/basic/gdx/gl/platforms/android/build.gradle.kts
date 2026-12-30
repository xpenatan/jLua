import java.io.File
import java.util.Properties

abstract class StageGdxJniLibs : Sync() {
    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty
}

plugins {
    alias(libs.plugins.androidApplication)
}

group = "lua.sample.gdx.gl.android"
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
    implementation(project(":samples:basic:gdx:gl:core"))
    implementation(libs.gdxBackendAndroid)

    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-armeabi-v7a") })
    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-arm64-v8a") })
    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-x86") })
    gdxNatives(variantOf(libs.gdxPlatform) { classifier("natives-x86_64") })
}

android {
    enableKotlin = false
    namespace = "lua.sample.gdx.gl.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "lua.sample.gdx.gl.android"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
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

fun adbExecutable(): String {
    val executable = if(System.getProperty("os.name").lowercase().contains("win")) "adb.exe" else "adb"
    val sdkRoots = mutableListOf<String>()
    val localPropertiesFile = rootProject.file("local.properties")
    if(localPropertiesFile.isFile) {
        val localProperties = Properties()
        localPropertiesFile.inputStream().use { localProperties.load(it) }
        localProperties.getProperty("sdk.dir")?.let { sdkRoots += it }
    }
    System.getenv("ANDROID_HOME")?.let { sdkRoots += it }
    System.getenv("ANDROID_SDK_ROOT")?.let { sdkRoots += it }
    sdkRoots.asSequence()
        .map { file("$it/platform-tools/$executable") }
        .firstOrNull { it.isFile }
        ?.let { return it.absolutePath }

    System.getenv("PATH").orEmpty().split(File.pathSeparator)
        .asSequence()
        .map { File(it, executable) }
        .firstOrNull { it.isFile }
        ?.let { return it.absolutePath }

    throw GradleException(
        "Could not find $executable. Set sdk.dir in local.properties, set ANDROID_HOME or ANDROID_SDK_ROOT, or add adb to PATH."
    )
}

tasks.register("lua_gdx_android_jni_build") {
    group = "samples"
    description = "Builds the jLua libGDX OpenGL Android JNI sample."
    dependsOn("assembleDebug")
}

tasks.register<Exec>("lua_gdx_android_jni_run") {
    group = "samples"
    description = "Installs and launches the jLua libGDX OpenGL Android JNI sample."
    dependsOn("installDebug")
    val command = mutableListOf(
        adbExecutable(),
        "shell",
        "am",
        "start",
        "-n",
        "lua.sample.gdx.gl.android/.LuaGdxAndroidActivity"
    )
    fun forwardSampleProperty(key: String) {
        val value = providers.gradleProperty(key).orNull ?: System.getProperty(key)
        if (!value.isNullOrBlank()) command.addAll(listOf("--es", key, value))
    }
    forwardSampleProperty("jlua.sample.exitAfterFrames")
    forwardSampleProperty("jlua.sample.failFast")
    commandLine(command)
}
