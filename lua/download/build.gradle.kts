import org.gradle.api.file.RelativePath
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    id("java")
}

val luaSourceRoot = layout.buildDirectory.dir("lua-source")
val luaArchiveFile = layout.buildDirectory.file("tmp/lua-source.zip")
val luaVersion = libs.versions.luaSource.get()

fun verifyLuaSourceVersion(sourceRoot: File) {
    val versionParts = luaVersion.split(".")
    if(versionParts.size != 3) {
        throw GradleException("Expected a three-part Lua version, got: $luaVersion")
    }
    val headerFile = sourceRoot.resolve("lua.h")
    if(!headerFile.isFile) {
        throw GradleException(
            "Missing downloaded Lua header: ${headerFile.absolutePath}. " +
                "Run :lua:download:lua_download_source."
        )
    }
    val header = headerFile.readText()
    val expectedDefines = mapOf(
        "LUA_VERSION_MAJOR_N" to versionParts[0],
        "LUA_VERSION_MINOR_N" to versionParts[1],
        "LUA_VERSION_RELEASE_N" to versionParts[2],
    )
    expectedDefines.forEach { (name, value) ->
        val pattern = Regex("""(?m)^\s*#define\s+${Regex.escape(name)}\s+${Regex.escape(value)}\s*$""")
        if(!pattern.containsMatchIn(header)) {
            throw GradleException(
                "Downloaded source is not Lua $luaVersion: missing $name=$value in ${headerFile.absolutePath}"
            )
        }
    }
}

tasks.register("lua_download_source") {
    group = "lua"
    description = "Downloads Lua $luaVersion source into the build directory."
    inputs.property("luaVersion", luaVersion)
    outputs.dir(luaSourceRoot)

    doLast {
        val sourceRoot = luaSourceRoot.get().asFile
        val archiveFile = luaArchiveFile.get().asFile
        val url = "https://github.com/lua/lua/archive/refs/tags/v$luaVersion.zip"
        println("URL: $url")
        delete(sourceRoot)
        archiveFile.parentFile.mkdirs()
        URL(url).openStream().use { input ->
            Files.copy(input, archiveFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        copy {
            from(zipTree(archiveFile)) {
                eachFile {
                    val strippedSegments = relativePath.segments.drop(1)
                    if(strippedSegments.isEmpty()) {
                        exclude()
                    }
                    else {
                        relativePath = RelativePath(!isDirectory, *strippedSegments.toTypedArray())
                    }
                }
                includeEmptyDirs = false
            }
            into(sourceRoot)
        }
        verifyLuaSourceVersion(sourceRoot)
        sourceRoot.resolve(".lua-version").writeText("$luaVersion\n")
        delete(archiveFile)
    }
}

tasks.register("lua_verify_source_version") {
    group = "verification"
    description = "Verifies that the downloaded Lua source is exactly $luaVersion."
    dependsOn("lua_download_source")
    inputs.property("luaVersion", luaVersion)
    inputs.file(luaSourceRoot.map { it.file("lua.h") })

    doLast {
        verifyLuaSourceVersion(luaSourceRoot.get().asFile)
    }
}
