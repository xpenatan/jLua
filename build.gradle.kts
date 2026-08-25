import java.util.Properties

plugins {
    id("java")
    alias(libs.plugins.easyPublishing)
}

allprojects  {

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
}

val examplesUseMavenArtifacts = Properties()
    .apply { rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use(::load) }
    .getProperty("examplesUseMavenArtifacts", libs.versions.examplesUseMavenArtifacts.get())
    .toBooleanStrict()

val jLuaGroup = libs.versions.jLuaGroup.get()
val jLuaSamplesMavenVersion = libs.versions.jLuaSamplesMavenVersion.get()

extra["examplesUseMavenArtifacts"] = examplesUseMavenArtifacts

if(examplesUseMavenArtifacts) {
    val jLuaPublishedModules = mapOf(
        ":extensions:lua-ext" to "lua-ext",
        ":lua:core" to "lua-core",
        ":lua:shared:jni" to "lua-jni",
        ":lua:shared:c" to "lua-c",
        ":lua:desktop:jni" to "lua-desktop-jni",
        ":lua:desktop:ffm" to "lua-ffm",
        ":lua:web:wasm" to "lua-web",
        ":lua:android:jni" to "lua-android",
    )

    subprojects {
        if(path.startsWith(":samples:")) {
            configurations.configureEach {
                resolutionStrategy.dependencySubstitution {
                    jLuaPublishedModules.forEach { (projectPath, artifactId) ->
                        substitute(project(projectPath))
                            .using(module("$jLuaGroup:$artifactId:$jLuaSamplesMavenVersion"))
                            .because("The jLua samples are configured to use Maven artifacts")
                    }
                }
            }
        }
    }
}

easyPublishing {
    modules(
        ":lua:core",
        ":lua:shared:jni",
        ":lua:shared:c",
        ":lua:desktop:jni",
        ":lua:desktop:ffm",
        ":lua:desktop:c",
        ":lua:web:wasm",
        ":lua:android:jni",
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
