plugins {
    id("java-library")
}

val moduleName = "lua-web"
base.archivesName.set(moduleName)
val classifiers = layout.buildDirectory.dir("classifiers")

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    withJavadocJar()
    withSourcesJar()
}

tasks.withType<Jar>().configureEach {
    if (name == "web_wasm_jar") from("src/wasm/resources")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = moduleName
            from(components["java"])
            artifact(classifiers.get().file("wasm-standalone.jar").asFile) {
                classifier = "wasm-standalone"
                if (!providers.gradleProperty("useStagedNatives").orNull.toBoolean()) {
                    builtBy(":lua:builder:web_wasm_release")
                }
            }
        }
    }
}
