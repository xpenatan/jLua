#pragma once

extern "C" {
#include "lua.h"
#include "lualib.h"
#include "lauxlib.h"
}

#include <cstdint>
#include <string>
#include <vector>
#include <iostream>
#include "RuntimeHelper.h"

class LuaState;


class LuaFunction
{
    public:
        LuaState* lua;

        virtual ~LuaFunction() {
        }

        virtual int onCall(LuaState* luaState) = 0;
};


static int lua_function2(lua_State* L);
static int lua_panic(lua_State* L);

class LuaState {

private:

public:
    lua_State * L;

    LuaState() {
        L = NULL;
    }

    // #### BEGIN LOW LEVEL LUA METHODS

    int x_lua_absindex(int idx)                                { return lua_absindex(L, idx); }
    void x_lua_arith(int op)                                   { lua_arith(L, op); }
    int x_lua_checkstack(int n)                                { return lua_checkstack(L, n); }
    int x_lua_compare(int index1, int index2, int op)          { return lua_compare(L, index1, index2, op); }
    void x_lua_concat(int n)                                   { lua_concat(L, n); }
    void x_lua_copy(int fromidx, int toidx)                    { lua_copy(L, fromidx, toidx); }
    void x_lua_createtable(int narr, int nrec)                 { lua_createtable(L, narr, nrec); }
    int x_lua_getfield(int index, const char* k)               { return lua_getfield(L, index, k); }

    int x_lua_getglobal(const char* name)                      { return lua_getglobal(L, name); }
    int x_lua_geti(int index, lua_Integer i)                   { return lua_geti(L, index, i); }
    int x_lua_getmetatable(int index)                          { return lua_getmetatable(L, index); }
    int x_lua_gettable(int index)                              { return lua_gettable(L, index); }
    int x_lua_gettop()                                         { return lua_gettop(L); }
    int x_lua_getiuservalue(int index, int n)                  { return lua_getiuservalue(L, index, n); }
    void x_lua_insert(int index)                               { lua_insert(L, index); }
    int x_lua_isboolean(int index)                             { return lua_isboolean(L, index); }
    int x_lua_iscfunction(int index)                           { return lua_iscfunction(L, index); }
    int x_lua_isfunction(int index)                            { return lua_isfunction(L, index); }
    int x_lua_isinteger(int index)                             { return lua_isinteger(L, index); }
    int x_lua_islightuserdata(int index)                       { return lua_islightuserdata(L, index); }
    int x_lua_isnil(int index)                                 { return lua_isnil(L, index); }
    int x_lua_isnone(int index)                                { return lua_isnone(L, index); }
    int x_lua_isnoneornil(int index)                           { return lua_isnoneornil(L, index); }
    int x_lua_isnumber(int index)                              { return lua_isnumber(L, index); }
    int x_lua_isstring(int index)                              { return lua_isstring(L, index); }
    int x_lua_istable(int index)                               { return lua_istable(L, index); }
    int x_lua_isthread(int index)                              { return lua_isthread(L, index); }
    int x_lua_isuserdata(int index)                            { return lua_isuserdata(L, index); }
    int x_lua_isyieldable()                                    { return lua_isyieldable(L); }
    void x_lua_len(int index)                                  { lua_len(L, index); }

    void x_lua_newtable()                                      { lua_newtable(L); }

    void* x_lua_newuserdatauv(size_t size, int nuvalue)        { return lua_newuserdatauv(L, size, nuvalue); }
    int x_lua_next(int index)                                  { return lua_next(L, index); }
    void x_lua_call(int nargs, int nresults)                   { lua_call(L, nargs, nresults); }
    int x_lua_pcall(int nargs, int nresults, int msgh)         { return lua_pcall(L, nargs, nresults, msgh); }
    void x_lua_pop(int n)                                      { lua_pop(L, n); }
    void x_lua_pushboolean(int b)                              { lua_pushboolean(L, b); }

    void x_lua_pushcclosure(LuaFunction* callback, int n) {
        callback->lua = this;
        auto pointer = reinterpret_cast<std::uintptr_t>(callback);
        lua_pushinteger(L, pointer);
        lua_rotate(L, -(n + 1), 1);
        lua_pushcclosure(L, lua_function2, 1 + n);
    }
    void x_lua_pushcfunction(LuaFunction* callback) {
        callback->lua = this;
        auto pointer = reinterpret_cast<std::uintptr_t>(callback);
        lua_pushinteger(L, pointer);
        lua_pushcclosure(L, &lua_function2, 1);
    }

    void x_lua_pushglobaltable()                               { lua_pushglobaltable(L); }
    void x_lua_pushinteger(lua_Integer n)                      { lua_pushinteger(L, n); }
    void x_lua_pushlightuserdata(void *p)                      { lua_pushlightuserdata(L, p); }
    const std::string x_lua_pushlstring(const char* s, size_t len) { return lua_pushlstring(L, s, len); }
    void x_lua_pushnil()                                       { lua_pushnil(L); }
    void x_lua_pushnumber(double n)                            { lua_pushnumber(L, n); }
    const std::string x_lua_pushstring(const char* s)          { return lua_pushstring(L, s); }
    int x_lua_pushthread()                                     { return lua_pushthread(L); }
    void x_lua_pushvalue(int index)                            { lua_pushvalue(L, index); }

    int x_lua_rawequal(int index1, int index2)                 { return lua_rawequal(L, index1, index2); }
    int x_lua_rawget(int index)                                { return lua_rawget(L, index); }
    int x_lua_rawgeti(int index, lua_Integer n)                { return lua_rawgeti(L, index, n); }

    void x_lua_rawset(int index)                               { lua_rawset(L, index); }
    void x_lua_rawseti(int index, lua_Integer i)               { lua_rawseti(L, index, i); }

    void x_lua_remove(int index)                               { lua_remove(L, index); }
    void x_lua_replace(int index)                              { lua_replace(L, index); }
    int x_lua_closethread(LuaState* from)                      { return lua_closethread(L, from == NULL ? NULL : from->L); }
    void x_lua_rotate(int index, int n)                        { lua_rotate(L, index, n); }

    void x_lua_setfield(int index, const char* k)              { lua_setfield(L, index, k); }
    void x_lua_setglobal(const char* name)                     { lua_setglobal(L, name); }
    void x_lua_seti(int index, lua_Integer n)                  { lua_seti(L, index, n); }

    int x_lua_setiuservalue(int index, int n)                  { return lua_setiuservalue(L, index, n); }
    int x_lua_setmetatable(int index)                          { return lua_setmetatable(L, index); }
    void x_lua_settable(int index)                             { lua_settable(L, index); }
    void x_lua_settop(int index)                               { lua_settop(L, index); }

    int x_lua_status()                                         { return lua_status(L); }
    size_t x_lua_stringtonumber(const char* s)                 { return lua_stringtonumber(L, s); }
    int x_lua_toboolean(int index)                             { return lua_toboolean(L, index); }

    void x_lua_toclose(int index)                              { lua_toclose(L, index); }
    lua_Integer x_lua_tointeger(int index)                     { return lua_tointeger(L, index); }

    lua_Number x_lua_tonumber(int index)                       { return lua_tonumber(L, index); }

    const void* x_lua_topointer(int index)                     { return lua_topointer(L, index); }
    const std::string x_lua_tostring(int index)                { return lua_tostring(L, index); }

    void* x_lua_touserdata(int index)                          { return lua_touserdata(L, index); }
    int x_lua_type(int index)                                  { return lua_type(L, index); }
    const std::string x_lua_typename(int tp)                   { return lua_typename(L, tp); }

    int x_lua_upvalueindex(int i)                              { return lua_upvalueindex(i); }
    lua_Number  x_lua_version()                                { return lua_version(L); }
    void x_lua_warning(const char* msg, int tocont)            { lua_warning(L, msg, tocont); }

    int x_lua_yield(int nresults)                              { return lua_yield(L, nresults); }

    // ### LUAL methods

    int x_luaL_loadstring(const char* s)                       { return luaL_loadstring(L, s); }


    bool hasLuaLError = false;
    std::string lastLuaLError;
    void x_luaL_error(const char* message) {
        lastLuaLError = message == NULL ? "" : message;
        hasLuaLError = true;
    }
    bool hasLuaLArgError = false;
    std::string lastLuaLArgError;
    int intArg = 0;
    void x_luaL_argerror(int arg, const char* extramsg) {
        lastLuaLArgError = extramsg == NULL ? "" : extramsg;
        hasLuaLArgError = true;
        intArg = arg;
    }

    bool checkVersion = false;
    void x_luaL_checkversion()                                 { checkVersion = true; }

    int x_luaL_newmetatable(const char* tname)                 { return luaL_newmetatable(L, tname); }
    int x_luaL_getmetafield(int obj, const char* e)            { return luaL_getmetafield(L, obj, e); }
    int x_luaL_getmetatable(const char* tname)                 { return luaL_getmetatable(L, tname); }
    int x_luaL_getsubtable(int idx, const char* fname)         { return luaL_getsubtable(L, idx, fname); }

    lua_Integer x_luaL_len(int index)                          { return luaL_len(L, index); }

    void x_luaL_pushfail()                                     { luaL_pushfail(L); }

    int x_luaL_ref(int t)                                      { return luaL_ref(L, t); }
    void x_luaL_unref(int t, int ref)                          { luaL_unref(L, t, ref); }
    int x_luaL_typeerror(int arg, const char* tname)           { return luaL_typeerror(L, arg, tname); }

    // #### END LOW LEVEL LUA METHODS

    void createContext() {
        L = luaL_newstate();
        luaL_openlibs(L);
        lua_atpanic(L, &lua_panic);
    }

    void destroyContext() {
        if (L != NULL) {
            lua_close(L);
            L = NULL;
        }
    }

    std::string dumpStack() {
        std::string stackStr = "";
        int i;
        int top = lua_gettop(L); /* depth of the stack */
        for (i = 1; i <= top; i++) { /* repeat for each level */
            int t = lua_type(L, i);
            int negI = (i - top) - 1;
            std::string position = "[" + std::to_string(i) + "][" + std::to_string(negI) + "]:";

            if (lua_isboolean(L, i)) {
                std::string val = lua_toboolean(L, i) ? "true" : "false";
                stackStr.append(position + val + "\n");
            }
            if (lua_isinteger(L, i)) {
                std::string val = std::to_string(lua_tointeger(L, i));
                stackStr.append(position + val + "\n");
            }
            else if (lua_isnumber(L, i)) {
                std::string val = std::to_string(lua_tonumber(L, i));
                stackStr.append(position + val + "\n");
            }
            else if (lua_isstring(L, i)) {
                std::string val = lua_tostring(L, i);
                stackStr.append(position + val + "\n");
            }
            else {
                const void* pointer = lua_topointer(L, i);
                auto addr = reinterpret_cast<std::uintptr_t>(pointer);
                std::string val = lua_typename(L, t);
                stackStr.append(position + val + " Addr: " + std::to_string(addr) + "\n");
            }
        }
        return stackStr;
    }

    std::string dumpTable() {
        return dumpTableRecursive(std::vector<std::string>(), 0);
    }

    static void setIntToVoid(void * pointer, int value) {
      int * data = (int *) pointer;
      *data = value;
    }

    static int getIntFromVoid(void * pointer) {
      int * data = (int *) pointer;
      return *data;
    }

private:
    std::string dumpTableRecursive(std::vector<std::string> vector, int indent) {
        if (lua_istable(L, -1) == 0) {
            return "";
        }

        auto addr = reinterpret_cast<std::uintptr_t>(lua_topointer(L, -1));
        vector.push_back(std::to_string(addr));

        std::string tableStr = "";
        std::string space = "-";
        for(int i = 0; i < indent; i++) {
            space += "--";
        }

        lua_pushnil(L);
        while (lua_next(L, -2) != 0) {
            int keyType = lua_type(L, -2);
            int valueType = lua_type(L, -1);
            std::string keyTypeStr = lua_typename(L, keyType);
            std::string valueTypeStr = lua_typename(L, valueType);
            auto addr = reinterpret_cast<std::uintptr_t>(lua_topointer(L, -1));
            std::string valueAddr = std::to_string(addr);
            std::string keyStr = "";
            std::string valueStr = "";
            std::string keyValueType = "[" + keyTypeStr + " = " + valueTypeStr + "]";

            if (lua_isinteger(L, -2)) {
                lua_Integer number = lua_tointeger(L, -2);
                keyStr = std::to_string(number);
            } 
            else if(lua_isnumber(L, -2)) {
                lua_Number number = lua_tonumber(L, -2);
                keyStr = std::to_string(number);
            }            
            else if(lua_isstring(L, -2)) {
                keyStr = lua_tostring(L, -2);
            }
            else {
                keyStr = keyTypeStr;
            }

            if (lua_isnumber(L, -1)) {
                valueStr = lua_tostring(L, -1);
                valueStr += " " + keyValueType;
            }
            else if (lua_isstring(L, -1)) {
                std::string val = lua_tostring(L, -1);
                valueStr += "'" + val + "'";
                valueStr += " " + keyValueType;
            }
            else {
                vector.push_back(valueAddr);
                valueStr = keyValueType + " - Addr: " + valueAddr;
            }
            
            tableStr.append(space + " " + keyStr + " = " + valueStr + "\n");

            if (lua_istable(L, -1)) {
                int count = 0;
                for (int i = 0; i < vector.size(); i++) {
                    std::string value = vector[i];
                    if (value == valueAddr) {
                        count++;
                    }
                }

                std::string stack = dumpStack();

                if (count < 2) {
                    tableStr += dumpTableRecursive(vector, indent + 1);
                }
            }
            lua_pop(L, 1);
        }
        return tableStr;
    }
};

static int lua_panic(lua_State* L) {
    const char* text = lua_tostring(L, -1);
    std::cout << "PANIC ERROR: " << text << std::endl;
    return 1;
}

static void validate(lua_State* L, LuaState* lua) {
    // Soluction to call erro after java call so the lua jump thing dont crash java.
    if (lua->checkVersion) {
        lua->checkVersion = false;
        luaL_checkversion(L);
    }
    if (lua->hasLuaLError) {
        std::string error = lua->lastLuaLError;
        lua->lastLuaLError.clear();
        lua->hasLuaLError = false;
        luaL_error(L, "%s", error.c_str());
    }
    else if (lua->hasLuaLArgError) {
        std::string error = lua->lastLuaLArgError;
        lua->lastLuaLArgError.clear();
        lua->hasLuaLArgError = false;
        luaL_argerror(L, lua->intArg, error.c_str());
    }
}

static int lua_function2(lua_State* L) {
    auto  ptr = lua_tointeger(L, lua_upvalueindex(1));
    LuaFunction* function = reinterpret_cast<LuaFunction*>(ptr);
    LuaState* lua = function->lua;
    int retValue = function->onCall(lua);
    validate(L, lua);
    return retValue;
}
