# jLua

Lua 5.5.1 bindings for desktop JNI, desktop FFM, Android JNI, and web.
The Gradle build uses the published jParser 2.0 snapshot pinned in
[the version catalog](gradle/libs.versions.toml).

## Snapshots

Pushes to `master` publish to the [Central snapshot repository](https://central.sonatype.com/repository/maven-snapshots/).
The version is the first seven characters of the commit SHA followed by
`-SNAPSHOT`. Run `./gradlew -q :printVersion` in a Git checkout to print its
snapshot version. GitHub Actions uses `GITHUB_SHA` for the same calculation.

Add the snapshot repository alongside Maven Central when consuming a snapshot.

```kotlin
repositories {
    mavenCentral()
    maven("https://central.sonatype.com/repository/maven-snapshots/")
}
```

## Build

Use JDK 25, CMake and the host C/C++ toolchain. Android also needs Ninja,
the Android SDK and an NDK selected by `ANDROID_NDK_HOME`. For web, activate
Emscripten with the SDK environment script and put Ninja on PATH.

Local sample launchers build the native JARs they need. To build the
bindings separately, run the tasks below. They download and verify Lua, check the wrapper against
[the IDL](lua/builder/src/main/cpp/lua55.idl) and generate Java sources.

```powershell
.\gradlew.bat :lua:builder:api_generate_sources
.\gradlew.bat :lua:builder:jni_windows_x64_release
.\gradlew.bat :lua:builder:ffm_windows_x64_release
.\gradlew.bat :lua:builder:jni_android_release
.\gradlew.bat :lua:builder:web_wasm_release
```

On Linux or macOS use `./gradlew` and replace `windows_x64` with the host's
`linux_x64`, `macos_x64` or `macos_arm64`. jParser writes each native JAR to
`lua/bindings/<backend>/build/classifiers/`. Android builds all four ABIs by
default. For a single local ABI, pass a property such as `-PandroidAbi=x86_64`.
Build the classifiers before running a separate Gradle invocation to publish.
CI collects them from each build host before publishing.

To develop against a sibling jParser checkout, add `-PuseLocalJParser=true`.
Override its default location with `-PjParserPath=...`.

## Using jParser 2.0

Compile shared code against `lua-core` with `compileOnly`. In the application,
add the Java binding and a runtime classifier for each target you ship.

| Target | Binding | Native classifiers |
| --- | --- | --- |
| Desktop JNI | `lua-jni` | `windows-x86_64`, `linux-x86_64`, `macos-x86_64`, `macos-aarch64` |
| Desktop FFM | `lua-ffm` | `windows-x86_64`, `linux-x86_64`, `macos-x86_64`, `macos-aarch64` |
| Android JNI | `lua-jni` | `android-arm64-v8a`, `android-armeabi-v7a`, `android-x86`, `android-x86_64` |
| Web | `lua-web` | `wasm-standalone` |

For example, an Android app that supports all four ABIs can use the following
dependencies with its chosen `jLuaVersion`.

```kotlin
dependencies {
    implementation("com.github.xpenatan.jLua:lua-jni:$jLuaVersion")
    runtimeOnly("com.github.xpenatan.jLua:lua-jni:$jLuaVersion:android-arm64-v8a")
    runtimeOnly("com.github.xpenatan.jLua:lua-jni:$jLuaVersion:android-armeabi-v7a")
    runtimeOnly("com.github.xpenatan.jLua:lua-jni:$jLuaVersion:android-x86")
    runtimeOnly("com.github.xpenatan.jLua:lua-jni:$jLuaVersion:android-x86_64")
}
```

Each Android classifier contains `lib/<abi>/liblua.so`. Gradle packages the
selected libraries in the APK. Only the Android apps need a manifest.
The optional `lua-ext` library manages the state and callback registrations.
Enable native access for desktop launchers with `--enable-native-access=ALL-UNNAMED`.

```java
LuaLoader.init((success, failure) -> {
    if (!success) throw new IllegalStateException(failure);
    LuaExt lua = new LuaExt();
    try {
        lua.registerGlobalFunction("twice", state -> {
            state.lua_pushinteger(state.lua_tointeger(1) * 2);
            return 1;
        });
        LuaErrorStatus status = lua.buildScript("assert(twice(21) == 42)");
        if (!status.isValid()) throw new IllegalStateException(status.getError());
    } finally {
        lua.dispose();
    }
});
```

- In a browser, call `LuaLoader.init` and wait for its callback. jParser
  loads `scripts/lua.js` and `scripts/lua.wasm` automatically. The web
  builders stage both files from the `wasm-standalone` classifier.
- For the low-level API, use `new Lua().createLuaState()` followed by `createContext()`
  to open the standard libraries, or `new Lua().luaL_newstate()` for a bare state.
  Call `lua_close()` on the main state and `close()` on owned wrappers.
  Lua manages coroutine lifetime. Keep a Lua reference to each live thread.
- String results are Java `String` values. Opaque pointers use `long`.
  Use `null` for an absent originating state. Check `isValid()` on the wrapper
  returned by `lua_tothread` when the stack value might not be a thread.
- `LuaFunction` is a functional interface. Low-level callers create one
  `LuaFunctionRegistration` per retained callback with `new Lua().createLuaFunctionRegistration()`,
  call `setCallback`, and keep it alive until the main state closes. Close the
  registrations afterwards. The state passed into a callback is borrowed for that call.

Edit the IDL, `lua/builder/src/main/cpp/custom` and `lua/base`.
jParser regenerates the Java roots under `lua/core` and `lua/bindings/{jni,ffm,web}`.
Generated Java stays out of Git.

## Lua 5.5 migration

jLua `5.5.1.0` is a breaking upgrade and does not provide deprecated or
compatibility aliases:

- Replace `lua_resetthread(index)` with `lua_closethread(null)`, or
  pass the originating state when closing a coroutine.
- Replace `lua_setuservalue(index)` with `lua_setiuservalue(index, 1)`.
- Replace `lua_concat(op, count)` with `lua_concat(count)`.
- `lua_absindex` now returns the absolute index.
- Lua integers and native sizes now use Java `long`.
- Replace the removed format-only `lua_pushfstring` binding with
  `lua_pushstring` for plain strings.

## Samples

[Basic](samples/basic) uses a Lua callback to animate the background.
[Signal Lab](samples/imgui) plots a Lua function in Dear ImGui. Each sample
has a shared Java module and separate libGDX and libFDX launchers for
desktop JNI, desktop FFM, Android JNI and WebGL.

The version catalog sets the default sample dependency mode.

```toml
examplesUseMavenArtifacts = "false"
```

To override the mode for one checkout without changing the version catalog,
add the matching property to the root `local.properties` file:

```properties
examplesUseMavenArtifacts=true
```

For one Gradle invocation, `-PexamplesUseMavenArtifacts=true` overrides
`local.properties`, which in turn overrides `gradle/libs.versions.toml`.

Maven mode uses the current commit's snapshot for all jLua dependencies.
To select another published snapshot or release, pass
`-PjLuaSamplesMavenVersion=<version>`. This changes the sample dependencies
without changing the version that gets published.

### ImGui Signal Lab

Both apps use the published jImGui hash in [the catalog](gradle/libs.versions.toml).
The libFDX ImGui sample uses the libFDX version from that publication. Basic
keeps its earlier libFDX plugin for the additional JavaScript target.

Run any of these desktop tasks.

```powershell
.\gradlew.bat lua_imgui_gdx_desktop_jni_run
.\gradlew.bat lua_imgui_fdx_desktop_jni_run
.\gradlew.bat lua_imgui_gdx_desktop_ffm_run
.\gradlew.bat lua_imgui_fdx_desktop_ffm_run
```

Choose **Harmonics**, **Beats** or **Pulse**. Change the function body to
`return math.sin(x + t)` and press **Run Lua**. The plot shows 256 values
per frame. **Cycles** changes the range of `x`, and **Speed** controls how
fast `t` advances. Pause the graph to inspect individual values. The editor
runs Lua in the application process with the standard libraries enabled.
Only run trusted code.

The [Lua code and stack handling](samples/imgui/shared/src/main/java/lua/sample/imgui/LuaSignal.java)
and [ImGui controls](samples/imgui/shared/src/main/java/lua/sample/imgui/SignalLab.java)
are shared. Dear ImGui draws the entire interface, including the editor and plot.
The [libGDX](samples/imgui/gdx/gl/core/src/main/java/lua/sample/imgui/gdx/LuaGdxImGui.java)
and [libFDX](samples/imgui/fdx/core/src/main/java/lua/sample/imgui/fdx/LuaFdxImGui.java)
adapters set up input and rendering.

The libFDX web launchers supply a plain preload listener to skip the default
UI Kit screen. TeaVM still needs the transitive `ui_kit` classes to compile
the published `backend_web` library.

Run a WasmGC launcher.

```powershell
.\gradlew.bat :samples:imgui:gdx:gl:platforms:web:gdx_teavm_web_wasm_run
.\gradlew.bat :samples:imgui:fdx:platforms:web:libfdx_web_run
```

For Android 10 or newer, install the apps on a connected device.
Open **jLua Signal Lab** for the
desired framework and tap the ImGui code field to use the on-screen keyboard.

```powershell
.\gradlew.bat :samples:imgui:gdx:gl:platforms:android:installDebug
.\gradlew.bat :samples:imgui:fdx:platforms:android:installDebug
```

### Basic

These commands run the desktop samples for 60 frames.

```powershell
.\gradlew.bat "--project-prop=jlua.sample.exitAfterFrames=60" "--project-prop=jlua.sample.failFast=true" :samples:basic:fdx:platforms:desktop-jni:lua_fdx_desktop_gl_jni_run
.\gradlew.bat "--project-prop=jlua.sample.exitAfterFrames=60" "--project-prop=jlua.sample.failFast=true" :samples:basic:fdx:platforms:desktop-ffm:lua_fdx_desktop_gl_ffm_run
.\gradlew.bat "--project-prop=jlua.sample.exitAfterFrames=60" "--project-prop=jlua.sample.failFast=true" :samples:basic:gdx:gl:platforms:desktop-jni:lua_gdx_desktop_jni_run
.\gradlew.bat "--project-prop=jlua.sample.exitAfterFrames=60" "--project-prop=jlua.sample.failFast=true" :samples:basic:gdx:gl:platforms:desktop-ffm:lua_gdx_desktop_ffm_run
```

The remaining OpenGL targets are available through:

```powershell
.\gradlew.bat :samples:basic:fdx:platforms:web:libfdx_web_js_webgl_run
.\gradlew.bat :samples:basic:fdx:platforms:web:libfdx_web_wasm_webgl_run
.\gradlew.bat :samples:basic:fdx:platforms:android:lua_fdx_android_gles_run

.\gradlew.bat :samples:basic:gdx:gl:platforms:web:lua_gdx_webgl_js_run
.\gradlew.bat :samples:basic:gdx:gl:platforms:web:lua_gdx_webgl_wasm_run
.\gradlew.bat :samples:basic:gdx:gl:platforms:android:lua_gdx_android_jni_run
```
