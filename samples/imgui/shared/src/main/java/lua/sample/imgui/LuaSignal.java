package lua.sample.imgui;

import lua.LuaState;
import lua.LuaTypes;
import lua.extension.LuaErrorStatus;
import lua.extension.LuaExt;

/** Compile the editor contents once and sample the waveform in one Lua call per frame. */
final class LuaSignal {
    private final LuaExt lua = new LuaExt();
    private final LuaState state = lua.getLuaState();
    final float[] values = new float[256];
    private String error;

    void compile(String body) {
        String script = """
                local points = {}
                local function wave(x, t)
                """ + body + """

                end
                function trace(t, cycles, count)
                    for i = 1, count do
                        local x = 2 * math.pi * cycles * (i - 1) / (count - 1)
                        local y = wave(x, t)
                        assert(type(y) == "number" and math.abs(y) < math.huge,
                               "Return a finite number for each point")
                        points[i] = y
                    end
                    return table.unpack(points)
                end
                """;
        try {
            check(lua.buildScript(script));
        }
        finally {
            state.lua_settop(0);
        }
    }

    void sample(double time, float cycles) {
        if(error != null) return;
        try {
            state.lua_getglobal("trace");
            state.lua_pushnumber(time);
            state.lua_pushnumber(cycles);
            state.lua_pushinteger(values.length);
            // Lua 5.5 caps fixed result counts at 250. Request all 256 samples.
            check(lua.callFunction(3, LuaTypes.LUA_MULTRET, 0));
            if(error == null && state.lua_gettop() != values.length) {
                error = "The waveform returned an unexpected number of samples.";
            }
            if(error == null) {
                for(int i = 0; i < values.length; i++) {
                    values[i] = (float)state.lua_tonumber(i + 1);
                }
            }
        }
        finally {
            // Pop both successful results and Lua's error object on failure.
            state.lua_settop(0);
        }
    }

    private void check(LuaErrorStatus status) {
        error = status.isValid() ? null : status.getError();
        if(!status.isValid() && (error == null || error.isEmpty())) {
            error = "Lua raised an error without a message.";
        }
    }

    String error() {
        return error;
    }

    void dispose() {
        lua.dispose();
    }
}
