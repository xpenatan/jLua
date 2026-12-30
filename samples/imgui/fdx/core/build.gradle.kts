plugins {
    id("java-library")
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = sourceCompatibility
}

dependencies {
    api(project(":samples:imgui:shared"))
    api(libs.imguiFdx)
    compileOnly(libs.imguiCore)
}
