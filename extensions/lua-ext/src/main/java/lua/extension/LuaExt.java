package lua.extension;

import java.util.ArrayList;
import java.util.HashMap;
import lua.Lua;
import lua.LuaFunction;
import lua.LuaFunctionRegistration;
import lua.LuaState;
import lua.extension.register.DefaultImportFunction;
import lua.extension.register.ImportListener;

public class LuaExt {

    private final Lua api = new Lua();
    private final ArrayList<LuaFunctionRegistration> registrations = new ArrayList<>();
    final LuaState luaState;
    private boolean disposed;

    private final HashMap<String, ImportListener> importMap;

    public LuaExt() {
        importMap = new HashMap<>();
        luaState = api.createLuaState();
        luaState.createContext();
        register(this);
    }

    public void dispose() {
        if(disposed) return;
        disposed = true;
        // Lua finalizers may still call Java while the context is closing.
        luaState.destroyContext();
        for(LuaFunctionRegistration registration : registrations) {
            registration.close();
        }
        registrations.clear();
        luaState.close();
    }

    public LuaState getLuaState() {
        return luaState;
    }

    private void pushFunction(LuaFunction function) {
        LuaFunctionRegistration registration = api.createLuaFunctionRegistration();
        registrations.add(registration);
        registration.setCallback(function);
        luaState.lua_pushcfunction(registration);
    }

    public void registerGlobalFunction(String name, LuaFunction function) {
        pushFunction(function);
        luaState.lua_setglobal(name);
    }

    /**
     *  Register function to table on top of the stack
     */
    public boolean registerFunction(String name, LuaFunction function) {
        if(luaState.lua_istable(-1) != 0) {
            pushFunction(function);
            luaState.lua_setfield(-2, name);
            return true;
        }
        return false;
    }

    public String dumpTable() {
        return dumpTable("", luaState);
    }

    public String dumpTable(String table) {
        luaState.lua_getglobal(table);
        return dumpTable(table, luaState);
    }

    public String dumpStack() {
        return dumpStack(luaState);
    }

    public LuaErrorStatus buildScript(String script) {
        LuaErrorStatus status = LuaErrorStatus.get();
        status.code = luaState.luaL_loadstring(script);
        if(status.isValid()) {
            status.code = luaState.lua_pcall(0, 0, 0);
        }
        status.error = "";
        if(!status.isValid()) {
            status.error = luaState.lua_tostring(-1);
        }
        return status;
    }

    /**
     * Call function
     */
    public LuaErrorStatus callFunction(int nargs, int nresults, int msgh) {
        LuaErrorStatus status = LuaErrorStatus.get();
        status.code = luaState.lua_pcall(nargs, nresults, msgh);
        status.error = "";
        if(!status.isValid()) {
            status.error = luaState.lua_tostring(-1);
        }
        return status;
    }

    public void addImportListener(String key, ImportListener importListener) {
        importMap.put(key, importListener);
    }

    public void removeImportListener(String key) {
        importMap.remove(key);
    }

    void register(LuaExt lua) {
        LuaFunction function = new DefaultImportFunction() {
            @Override
            public int onImport(LuaState luaState) {
                String importParam = luaState.lua_tostring(-1);
                ImportListener importListener = importMap.get(importParam);
                if(importListener != null) {
                    luaState.lua_pop(-1);
                    return importListener.onImport(luaState);
                }
                else {
                    luaState.luaL_error("Import param is not registered: " + importParam);
                }
                return 0;
            }
        };
        LuaLibrary.addLibrary(lua, "java.import", function);
    }


    /**
     * Return the table log on top of the stack
     */
    public static String dumpTable(String table, LuaState luaState) {
        String dumpTable = "";
        boolean containsTable = luaState.lua_istable(-1) != 0;
        if(containsTable) {
            String s = luaState.dumpTable();
            long addr = luaState.lua_topointer(-1);
            dumpTable += "### BEGIN TABLE ###\nTable: " + table + " - Addr: " + addr + "\n"+ s + "### END TABLE ###";
        }
        else {
            dumpTable = table + " is not a table";
        }

        return dumpTable;
    }

    public static String dumpStack(LuaState luaState) {
        String s = luaState.dumpStack();
        return "### BEGIN STACK ###\n" + s + "### END STACK ###";
    }
}
