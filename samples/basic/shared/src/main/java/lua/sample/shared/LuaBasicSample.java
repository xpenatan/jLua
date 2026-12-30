package lua.sample.shared;

import lua.LuaFunction;
import lua.LuaLoader;
import lua.LuaState;
import lua.extension.LuaErrorStatus;
import lua.extension.LuaExt;

public final class LuaBasicSample {
    private static final long INTEGER_SMOKE_VALUE = 4_294_967_297L;
    private static final String SCRIPT =
            "assert(_VERSION == \"Lua 5.5\", \"Expected Lua 5.5, got \" .. tostring(_VERSION))\n" +
            "local time = 0.0\n" +
            "function render(delta)\n" +
            "    time = time + delta\n" +
            "    local red = 0.12 + (math.sin(time * 0.90) + 1.0) * 0.20\n" +
            "    local green = 0.16 + (math.sin(time * 1.30 + 1.2) + 1.0) * 0.18\n" +
            "    local blue = 0.24 + (math.sin(time * 1.70 + 2.4) + 1.0) * 0.22\n" +
            "    host_clear(red, green, blue, 1.0)\n" +
            "end\n";

    private final LuaBasicSampleHost host;
    private LuaExt lua;
    private int exitAfterFrames;
    private boolean failFast;
    private int renderedFrames;
    private volatile boolean ready;
    private volatile boolean failed;
    private String failureMessage;

    public LuaBasicSample(LuaBasicSampleHost host) {
        if(host == null) {
            throw new IllegalArgumentException("Sample host cannot be null");
        }
        this.host = host;
    }

    public void create() {
        exitAfterFrames = intProperty("jlua.sample.exitAfterFrames", -1);
        failFast = booleanProperty("jlua.sample.failFast", false);
        LuaLoader.init((isSuccess, error) -> {
            if(!isSuccess) {
                fail("jLua failed to initialize", error);
                return;
            }
            lua = new LuaExt();
            registerHostFunctions();
            LuaErrorStatus status = lua.buildScript(SCRIPT);
            if(!status.isValid()) {
                fail(status.getError(), null);
                return;
            }
            if(!verifyIntegerRoundTrip()) {
                return;
            }
            ready = true;
            host.log("jLua sample initialized, backend=" + host.backendName());
        });
    }

    public void render() {
        if(!ready || failed) {
            host.clear(0.08f, 0.10f, 0.13f, 1.0f);
            if(failed && failFast) {
                throw new IllegalStateException(failureMessage);
            }
            return;
        }

        LuaState luaState = lua.getLuaState();
        luaState.lua_getglobal("render");
        if(luaState.lua_isfunction(-1) == 0) {
            luaState.lua_pop(1);
            fail("Lua script does not define render(delta)", null);
            return;
        }
        luaState.lua_pushnumber(host.deltaTime());
        LuaErrorStatus status = lua.callFunction(1, 0, 0);
        if(!status.isValid()) {
            fail(status.getError(), null);
            return;
        }

        renderedFrames++;
        if(exitAfterFrames > 0 && renderedFrames == exitAfterFrames) {
            host.log("jLua sample completed " + renderedFrames + " frames");
            host.requestExit();
        }
    }

    public void dispose() {
        if(lua != null) {
            lua.dispose();
            lua = null;
        }
        ready = false;
    }

    private void registerHostFunctions() {
        lua.registerGlobalFunction("host_clear", new LuaFunction() {
            @Override
            public int invoke(LuaState luaState) {
                float red = (float)luaState.lua_tonumber(1);
                float green = (float)luaState.lua_tonumber(2);
                float blue = (float)luaState.lua_tonumber(3);
                float alpha = (float)luaState.lua_tonumber(4);
                host.clear(red, green, blue, alpha);
                return 0;
            }
        });
    }

    private boolean verifyIntegerRoundTrip() {
        LuaState luaState = lua.getLuaState();
        luaState.lua_pushinteger(INTEGER_SMOKE_VALUE);
        luaState.lua_setglobal("__jlua_integer_smoke");
        luaState.lua_getglobal("__jlua_integer_smoke");

        if(luaState.lua_isinteger(-1) == 0) {
            luaState.lua_pop(1);
            fail("jLua did not preserve the Lua integer type", null);
            return false;
        }

        long actual = luaState.lua_tointeger(-1);
        luaState.lua_pop(1);
        luaState.lua_pushnil();
        luaState.lua_setglobal("__jlua_integer_smoke");
        if(actual != INTEGER_SMOKE_VALUE) {
            fail(
                    "jLua 64-bit integer round-trip failed: expected " +
                            INTEGER_SMOKE_VALUE + ", got " + actual,
                    null
            );
            return false;
        }
        return true;
    }

    private void fail(String message, Throwable error) {
        failureMessage = message;
        failed = true;
        host.error(message, error);
    }

    private static int intProperty(String name, int fallback) {
        String value = System.getProperty(name);
        if(value == null || value.trim().length() == 0) {
            return fallback;
        }
        return Integer.parseInt(value.trim());
    }

    private static boolean booleanProperty(String name, boolean fallback) {
        String value = System.getProperty(name);
        if(value == null || value.trim().length() == 0) {
            return fallback;
        }
        return Boolean.parseBoolean(value.trim());
    }
}
