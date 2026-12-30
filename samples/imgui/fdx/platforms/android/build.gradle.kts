plugins {
    alias(libs.plugins.androidApplication)
}

group = "lua.sample.imgui.fdx"
val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean

android {
    enableKotlin = false
    namespace = "lua.sample.imgui.fdx"
    compileSdk = 36
    sourceSets["main"].java.directories.add(rootProject.file("samples/imgui/shared/src/android/java").absolutePath)

    defaultConfig {
        applicationId = "lua.sample.imgui.fdx"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
        isCoreLibraryDesugaringEnabled = true
    }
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
    coreLibraryDesugaring(libs.desugarJdkLibs)
    implementation(project(":samples:imgui:fdx:core"))
    implementation(libs.imguiAndroid)
    implementation(libs.imguiFdxBackendAndroid)
}
