plugins {
    id("java-library")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = sourceCompatibility
}

dependencies {
    api(project(":samples:imgui:shared"))
    api(libs.imguiGdxGl)
    compileOnly(libs.imguiCore)
}
