plugins {
    id("java-library")
}

val moduleName = "lua-ffm"
base.archivesName.set(moduleName)
val classifiers = layout.buildDirectory.dir("classifiers")

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
    withJavadocJar()
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = moduleName
            from(components["java"])
            fun nativeJar(platform: String) {
                val binary = classifiers.get().file("$platform.jar").asFile
                if (binary.isFile) artifact(binary) { classifier = platform }
            }
            nativeJar("windows-x86_64")
            nativeJar("linux-x86_64")
            nativeJar("macos-x86_64")
            nativeJar("macos-aarch64")
        }
    }
}
