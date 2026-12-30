plugins {
    id("java-library")
}

val examplesUseMavenArtifacts = rootProject.extra["examplesUseMavenArtifacts"] as Boolean

val luaExt = if (examplesUseMavenArtifacts) libs.jluaExt else project(":extensions:lua-ext")
val luaCore = if (examplesUseMavenArtifacts) libs.jluaCore else project(":lua:core")

dependencies {
    implementation(luaExt)
    compileOnly(luaCore)
    compileOnly(libs.imguiCore)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
