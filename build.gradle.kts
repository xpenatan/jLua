import java.util.Properties

plugins {
    id("java")
    alias(libs.plugins.easyPublishing)
}

val buildVersion = if (extra["easyPublishing.releaseRequested"] == true) libs.versions.jLuaRelease.get()
    else libs.versions.jLuaSnapshot.get()

tasks.register("printVersion") {
    doLast { println(buildVersion) }
}

allprojects {
    version = buildVersion

    repositories {
        mavenLocal {
            content {
                excludeGroup("com.github.xpenatan.jParser")
            }
        }
        google()
        mavenCentral()
        maven { url = uri("https://central.sonatype.com/repository/maven-snapshots/") }
        maven { url = uri("https://jitpack.io") }
        maven {
            url = uri("http://teavm.org/maven/repository/")
            isAllowInsecureProtocol = true
        }
    }

    configurations.configureEach {
        // Check for updates every sync
        resolutionStrategy.cacheChangingModulesFor(0, "seconds")
    }

    // The web plugins also register a C generator. jLua only uses TeaVM for the browser.
    pluginManager.withPlugin("org.teavm") {
        tasks.named("generateC") {
            enabled = false
        }
    }
}

val examplesUseMavenArtifacts = providers.gradleProperty("examplesUseMavenArtifacts").orNull ?: Properties()
    .apply { rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use(::load) }
    .getProperty("examplesUseMavenArtifacts", libs.versions.examplesUseMavenArtifacts.get())

extra["examplesUseMavenArtifacts"] = examplesUseMavenArtifacts.toBooleanStrict()
val hostArch = System.getProperty("os.arch")
extra["desktopClassifier"] = when {
    System.getProperty("os.name").startsWith("Windows") -> "windows-x86_64"
    System.getProperty("os.name").startsWith("Mac") ->
        if (hostArch == "aarch64" || hostArch == "arm64") "macos-aarch64" else "macos-x86_64"
    else -> "linux-x86_64"
}

easyPublishing {
    modules(
        ":lua:core",
        ":lua:bindings:jni",
        ":lua:bindings:ffm",
        ":lua:bindings:web",
        ":extensions:lua-ext"
    )

    groupId.set(libs.versions.jLuaGroup)
    releaseVersion.set(libs.versions.jLuaRelease)
    snapshotVersion.set(libs.versions.jLuaSnapshot)

    snapshotRepositoryUrl.set("https://central.sonatype.com/repository/maven-snapshots/")
    releaseRepositoryUrl.set("https://central.sonatype.com")
    username.set(providers.environmentVariable("CENTRAL_PORTAL_USERNAME"))
    password.set(providers.environmentVariable("CENTRAL_PORTAL_PASSWORD"))
    signingKey.set(providers.environmentVariable("SIGNING_KEY"))
    signingPassword.set(providers.environmentVariable("SIGNING_PASSWORD"))

    pomName.set(libs.versions.jLuaName)
    pomDescription.set("Lua Java Bindings")
    projectUrl.set("https://github.com/xpenatan/jLua")

    developerId.set("Xpe")
    developerName.set("Natan")

    scmUrl.set("https://github.com/xpenatan/jLua")
    scmConnection.set("scm:git:https://github.com/xpenatan/jLua.git")
    scmDeveloperConnection.set("scm:git:ssh://git@github.com/xpenatan/jLua.git")
}

// The core is a compile-only API. Each runtime ships its own implementation.
fun Project.configureLuaHelpers() {
    pluginManager.withPlugin("java") {
        extensions.getByType<SourceSetContainer>().named("main") {
            java.srcDir(rootProject.file("lua/base/src/main/java"))
        }
        tasks.matching { it.name == "sourcesJar" || it.name == "javadoc" }.configureEach {
            dependsOn(":lua:builder:api_generate_sources")
        }
    }
}

// Keep each jParser classifier at the same path on build and publishing hosts.
fun Project.configureLuaBinding() {
    configureLuaHelpers()
    val classifiers = layout.buildDirectory.dir("classifiers")
    tasks.withType<Jar>().configureEach {
        if (name.endsWith("_jar")) {
            destinationDirectory.set(classifiers)
            archiveFileName.set(archiveClassifier.map { "$it.jar" })
        }
    }
}

project(":lua:core").configureLuaHelpers()
project(":lua:bindings:jni").configureLuaBinding()
project(":lua:bindings:ffm").configureLuaBinding()
project(":lua:bindings:web").configureLuaBinding()
