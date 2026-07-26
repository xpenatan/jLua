plugins {
    alias(libs.plugins.androidLibrary)
}

val moduleName = "lua-android"

android {
    enableKotlin = false
    namespace = "lua"
    compileSdk = 35

    defaultConfig {
        minSdk = 21
    }

    sourceSets {
        named("main") {
            jniLibs.srcDirs("$projectDir/../../builder/build/c++/libs/android")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    publishing {
        singleVariant("release")
    }
}

dependencies {
    api(project(":lua:shared:jni"))
    api(libs.bundles.jParserAndroid)
    runtimeOnly(libs.jParserRuntimeAndroidX86)
    runtimeOnly(libs.jParserRuntimeAndroidX8664)
    runtimeOnly(libs.jParserRuntimeAndroidArmeabiV7a)
    runtimeOnly(libs.jParserRuntimeAndroidArm64V8a)
}

tasks.named("preBuild") {
    dependsOn(":lua:builder:jParser_build_android_jni")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = moduleName
            afterEvaluate {
                from(components["release"])
            }
        }
    }
}
