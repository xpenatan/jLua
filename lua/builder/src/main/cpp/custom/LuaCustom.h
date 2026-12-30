#pragma once

extern "C" {
#include "lua.h"
#include "lualib.h"
#include "lauxlib.h"
}

#include <algorithm>
#include <cstdint>
#include <iostream>
#include <string>
#include <vector>
#include <functional>
#include <utility>

class LuaState;

static std::string luaCopyString(const char* value) {
    return value == NULL ? std::string() : std::string(value);
}

static std::string luaCopyString(const char* value, size_t length) {
    return value == NULL ? std::string() : std::string(value, length);
}

static size_t luaBoundedStringLength(const char* value, size_t requestedLength) {
    if (value == NULL) {
        return 0;
    }
    return std::min(requestedLength, std::char_traits<char>::length(value));
}

class LuaDebug {
public:
    lua_Debug value{};

    LuaDebug() = default;

    int getEvent() const                                      { return value.event; }
    std::string getName() const                               { return luaCopyString(value.name); }
    std::string getNameWhat() const                           { return luaCopyString(value.namewhat); }
    std::string getWhat() const                               { return luaCopyString(value.what); }
    std::string getSource() const                             { return luaCopyString(value.source, value.source == NULL ? 0 : value.srclen); }
    size_t getSourceLength() const                            { return value.srclen; }
    int getCurrentLine() const                                { return value.currentline; }
    int getLineDefined() const                                { return value.linedefined; }
    int getLastLineDefined() const                            { return value.lastlinedefined; }
    int getUpvalueCount() const                               { return value.nups; }
    int getParameterCount() const                             { return value.nparams; }
    int getIsVararg() const                                   { return value.isvararg; }
    int getExtraArgumentCount() const                         { return value.extraargs; }
    int getIsTailCall() const                                 { return value.istailcall; }
    int getFirstTransferredValue() const                      { return value.ftransfer; }
    int getTransferredValueCount() const                      { return value.ntransfer; }
    std::string getShortSource() const                        { return luaCopyString(value.short_src); }
};

class LuaBuffer {
public:
    luaL_Buffer value{};

    LuaBuffer() = default;
};

// A registration owns one jParser callback slot for the lifetime of its Lua closures.
class LuaFunctionRegistration {
    std::function<int(LuaState*)> callback;
public:
    void setCallback(std::function<int(LuaState*)> listener) { callback = std::move(listener); }
    int onCall(LuaState* state) const { return callback ? callback(state) : 0; }
};

static int lua_function2(lua_State* L);
static int lua_panic(lua_State* L);
static void validate(lua_State* L, LuaState* lua);

class LuaState {
public:
    lua_State* L = NULL;

    LuaState() = default;
    explicit LuaState(lua_State* state) : L(state) {
    }

    // #### BEGIN LOW LEVEL LUA METHODS

    // State and stack management
    void x_lua_close()                                        { if (L != NULL) { lua_close(L); L = NULL; } }
    LuaState x_lua_newthread()                                { return LuaState(lua_newthread(L)); }
    int x_lua_closethread(LuaState* from)                     { return lua_closethread(L, from == NULL ? NULL : from->L); }
    int x_lua_absindex(int idx)                               { return lua_absindex(L, idx); }
    int x_lua_gettop()                                        { return lua_gettop(L); }
    void x_lua_settop(int index)                              { lua_settop(L, index); }
    void x_lua_pushvalue(int index)                           { lua_pushvalue(L, index); }
    void x_lua_rotate(int index, int n)                       { lua_rotate(L, index, n); }
    void x_lua_copy(int fromidx, int toidx)                   { lua_copy(L, fromidx, toidx); }
    int x_lua_checkstack(int n)                               { return lua_checkstack(L, n); }
    void x_lua_xmove(LuaState* to, int n)                     { if (to != NULL) lua_xmove(L, to->L, n); }

    // Stack access and conversion
    int x_lua_isnumber(int index)                             { return lua_isnumber(L, index); }
    int x_lua_isstring(int index)                             { return lua_isstring(L, index); }
    int x_lua_iscfunction(int index)                          { return lua_iscfunction(L, index); }
    int x_lua_isinteger(int index)                            { return lua_isinteger(L, index); }
    int x_lua_isuserdata(int index)                           { return lua_isuserdata(L, index); }
    int x_lua_type(int index)                                 { return lua_type(L, index); }
    std::string x_lua_typename(int type)                      { return luaCopyString(lua_typename(L, type)); }
    lua_Number x_lua_tonumberx(int index)                     { int success = 0; lua_Number result = lua_tonumberx(L, index, &success); lastConversionSuccess = success; return result; }
    lua_Integer x_lua_tointegerx(int index)                   { int success = 0; lua_Integer result = lua_tointegerx(L, index, &success); lastConversionSuccess = success; return result; }
    int x_lua_toboolean(int index)                            { return lua_toboolean(L, index); }
    const void* x_lua_tolstring(int index)                    { const char* result = lua_tolstring(L, index, &lastStringLength); return result; }
    lua_Unsigned x_lua_rawlen(int index)                      { return lua_rawlen(L, index); }
    void* x_lua_touserdata(int index)                         { return lua_touserdata(L, index); }
    LuaState x_lua_tothread(int index)                        { return LuaState(lua_tothread(L, index)); }
    const void* x_lua_topointer(int index)                    { return lua_topointer(L, index); }

    // Convenience type checks
    int x_lua_isboolean(int index)                            { return lua_isboolean(L, index); }
    int x_lua_isfunction(int index)                           { return lua_isfunction(L, index); }
    int x_lua_islightuserdata(int index)                      { return lua_islightuserdata(L, index); }
    int x_lua_isnil(int index)                                { return lua_isnil(L, index); }
    int x_lua_isnone(int index)                               { return lua_isnone(L, index); }
    int x_lua_isnoneornil(int index)                          { return lua_isnoneornil(L, index); }
    int x_lua_istable(int index)                              { return lua_istable(L, index); }
    int x_lua_isthread(int index)                             { return lua_isthread(L, index); }

    // Arithmetic and comparison
    void x_lua_arith(int op)                                  { lua_arith(L, op); }
    int x_lua_rawequal(int index1, int index2)                { return lua_rawequal(L, index1, index2); }
    int x_lua_compare(int index1, int index2, int op)         { return lua_compare(L, index1, index2, op); }

    // Push operations
    void x_lua_pushnil()                                      { lua_pushnil(L); }
    void x_lua_pushnumber(lua_Number n)                       { lua_pushnumber(L, n); }
    void x_lua_pushinteger(lua_Integer n)                     { lua_pushinteger(L, n); }
    std::string x_lua_pushlstring(const char* string, size_t length) { size_t safeLength = luaBoundedStringLength(string, length); return luaCopyString(lua_pushlstring(L, string, safeLength), safeLength); }
    std::string x_lua_pushstring(const char* string)          { return luaCopyString(lua_pushstring(L, string)); }
    std::string x_lua_pushliteral(const char* string)         { return luaCopyString(lua_pushstring(L, string)); }
    void x_lua_pushcclosure(LuaFunctionRegistration* callback, int n) {
        if (callback == NULL) {
            lua_pushnil(L);
            return;
        }
        lua_pushlightuserdata(L, callback);
        lua_rotate(L, -(n + 1), 1);
        lua_pushcclosure(L, lua_function2, 1 + n);
    }
    void x_lua_pushcfunction(LuaFunctionRegistration* callback) {
        if (callback == NULL) {
            lua_pushnil(L);
            return;
        }
        lua_pushlightuserdata(L, callback);
        lua_pushcclosure(L, &lua_function2, 1);
    }
    void x_lua_pushboolean(int value)                         { lua_pushboolean(L, value); }
    void x_lua_pushlightuserdata(void* pointer)               { lua_pushlightuserdata(L, pointer); }
    int x_lua_pushthread()                                    { return lua_pushthread(L); }

    // Get operations
    int x_lua_getglobal(const char* name)                     { return lua_getglobal(L, name); }
    int x_lua_gettable(int index)                             { return lua_gettable(L, index); }
    int x_lua_getfield(int index, const char* key)            { return lua_getfield(L, index, key); }
    int x_lua_geti(int index, lua_Integer n)                  { return lua_geti(L, index, n); }
    int x_lua_rawget(int index)                               { return lua_rawget(L, index); }
    int x_lua_rawgeti(int index, lua_Integer n)               { return lua_rawgeti(L, index, n); }
    int x_lua_rawgetp(int index, const void* pointer)         { return lua_rawgetp(L, index, pointer); }
    void x_lua_createtable(int narr, int nrec)                { lua_createtable(L, narr, nrec); }
    void x_lua_newtable()                                     { lua_newtable(L); }
    void* x_lua_newuserdatauv(size_t size, int nuvalue)       { return lua_newuserdatauv(L, size, nuvalue); }
    int x_lua_getmetatable(int index)                         { return lua_getmetatable(L, index); }
    int x_lua_getiuservalue(int index, int n)                 { return lua_getiuservalue(L, index, n); }

    // Set operations
    void x_lua_setglobal(const char* name)                    { lua_setglobal(L, name); }
    void x_lua_settable(int index)                            { lua_settable(L, index); }
    void x_lua_setfield(int index, const char* key)           { lua_setfield(L, index, key); }
    void x_lua_seti(int index, lua_Integer n)                 { lua_seti(L, index, n); }
    void x_lua_rawset(int index)                              { lua_rawset(L, index); }
    void x_lua_rawseti(int index, lua_Integer n)              { lua_rawseti(L, index, n); }
    void x_lua_rawsetp(int index, const void* pointer)        { lua_rawsetp(L, index, pointer); }
    int x_lua_setmetatable(int index)                         { return lua_setmetatable(L, index); }
    int x_lua_setiuservalue(int index, int n)                 { return lua_setiuservalue(L, index, n); }

    // Calls, coroutines, warnings, and GC
    void x_lua_call(int nargs, int nresults)                  { lua_call(L, nargs, nresults); }
    int x_lua_pcall(int nargs, int nresults, int msgh)        { return lua_pcall(L, nargs, nresults, msgh); }
    int x_lua_resume(LuaState* from, int nargs)               { int results = 0; int status = lua_resume(L, from == NULL ? NULL : from->L, nargs, &results); lastResumeResults = results; return status; }
    int x_lua_status()                                        { return lua_status(L); }
    int x_lua_isyieldable()                                   { return lua_isyieldable(L); }
    int x_lua_yield(int nresults)                             { yieldResults = nresults; hasLuaYield = true; return 0; }
    void x_lua_warning(const char* message, int tocont)       { lua_warning(L, message, tocont); }
    int x_lua_gc(int what, size_t data, int param, int value) {
        switch (what) {
            case LUA_GCSTEP: return lua_gc(L, what, data);
            case LUA_GCPARAM: return lua_gc(L, what, param, value);
            default: return lua_gc(L, what);
        }
    }

    // Miscellaneous core API
    void x_lua_error()                                        { hasLuaErrorObject = true; }
    int x_lua_next(int index)                                 { return lua_next(L, index); }
    void x_lua_concat(int n)                                  { lua_concat(L, n); }
    void x_lua_len(int index)                                 { lua_len(L, index); }
    std::string x_lua_numbertocstring(int index) {
        char buffer[LUA_N2SBUFFSZ];
        unsigned length = lua_numbertocstring(L, index, buffer);
        return length == 0 ? std::string() : std::string(buffer, length - 1);
    }
    int x_lua_numbertointeger(lua_Number number) {
        // lua_numbertointeger is documented by Lua, but it is an internal
        // macro rather than part of the installed public headers.  Let Lua's
        // public conversion path perform the same exact/range checks.
        lua_pushnumber(L, number);
        lastIntegerConversion = lua_tointegerx(L, -1, &lastConversionSuccess);
        lua_pop(L, 1);
        return lastConversionSuccess;
    }
    size_t x_lua_stringtonumber(const char* string)            { return lua_stringtonumber(L, string); }
    void x_lua_toclose(int index)                             { lua_toclose(L, index); }
    void x_lua_closeslot(int index)                           { lua_closeslot(L, index); }
    lua_Integer x_lua_tointeger(int index)                    { return lua_tointeger(L, index); }
    lua_Number x_lua_tonumber(int index)                      { return lua_tonumber(L, index); }
    std::string x_lua_tostring(int index)                     { size_t length = 0; const char* value = lua_tolstring(L, index, &length); lastStringLength = length; return luaCopyString(value, length); }
    void x_lua_pop(int n)                                     { lua_pop(L, n); }
    void x_lua_insert(int index)                              { lua_insert(L, index); }
    void x_lua_remove(int index)                              { lua_remove(L, index); }
    void x_lua_replace(int index)                             { lua_replace(L, index); }
    void x_lua_pushglobaltable()                              { lua_pushglobaltable(L); }
    void x_lua_register(const char* name, LuaFunctionRegistration* callback) { x_lua_pushcfunction(callback); lua_setglobal(L, name); }
    // The trampoline occupies native upvalue 1. Hide it so Java callbacks see
    // the same 1-based user-upvalue indices as an ordinary lua_CFunction.
    int x_lua_upvalueindex(int i)                             { return lua_upvalueindex(i + 1); }
    lua_Number x_lua_version()                                { return lua_version(L); }
    const void* x_lua_getextraspace()                         { return lua_getextraspace(L); }

    // Debug API that does not require a C callback
    int x_lua_getstack(int level, LuaDebug* debug)            { return debug == NULL ? 0 : lua_getstack(L, level, &debug->value); }
    int x_lua_getinfo(const char* what, LuaDebug* debug)      { return debug == NULL ? 0 : lua_getinfo(L, what, &debug->value); }
    std::string x_lua_getlocal(LuaDebug* debug, int n)        { return luaCopyString(lua_getlocal(L, debug == NULL ? NULL : &debug->value, n)); }
    std::string x_lua_setlocal(LuaDebug* debug, int n)        { return luaCopyString(lua_setlocal(L, debug == NULL ? NULL : &debug->value, n)); }
    std::string x_lua_getupvalue(int functionIndex, int n)    { return luaCopyString(lua_getupvalue(L, functionIndex, n)); }
    std::string x_lua_setupvalue(int functionIndex, int n)    { return luaCopyString(lua_setupvalue(L, functionIndex, n)); }
    void* x_lua_upvalueid(int functionIndex, int n)           { return lua_upvalueid(L, functionIndex, n); }
    void x_lua_upvaluejoin(int functionIndex1, int n1, int functionIndex2, int n2) { lua_upvaluejoin(L, functionIndex1, n1, functionIndex2, n2); }
    int x_lua_gethookmask()                                   { return lua_gethookmask(L); }
    int x_lua_gethookcount()                                  { return lua_gethookcount(L); }

    // Auxiliary library
    int x_luaL_callmeta(int objectIndex, const char* eventName) { return luaL_callmeta(L, objectIndex, eventName); }
    const void* x_luaL_tolstring(int index)                   { const char* result = luaL_tolstring(L, index, &lastStringLength); return result; }
    void x_luaL_argerror(int arg, const char* extraMessage)   { deferArgError(arg, extraMessage); }
    int x_luaL_typeerror(int arg, const char* typeName)       { deferTypeError(arg, typeName); return 0; }
    const void* x_luaL_checklstring(int arg) {
        const char* value = lua_tolstring(L, arg, &lastStringLength);
        if (value == NULL) {
            lastStringLength = 0;
            deferTypeError(arg, "string");
        }
        return value;
    }
    const void* x_luaL_optlstring(int arg, const char* defaultValue) {
        if (lua_isnoneornil(L, arg)) {
            if (defaultValue == NULL) {
                lastOptionalString.clear();
                lastStringLength = 0;
                return NULL;
            }
            // The Java-to-native UTF-8 argument is released when the generated
            // bridge returns.  Keep an owned copy so the returned pointer has a
            // useful lifetime, matching Lua-owned string pointers more closely.
            lastOptionalString = defaultValue;
            lastStringLength = lastOptionalString.size();
            return lastOptionalString.data();
        }
        return x_luaL_checklstring(arg);
    }
    lua_Number x_luaL_checknumber(int arg) {
        int success = 0;
        lua_Number result = lua_tonumberx(L, arg, &success);
        if (!success) deferTypeError(arg, "number");
        return result;
    }
    lua_Number x_luaL_optnumber(int arg, lua_Number defaultValue) { return lua_isnoneornil(L, arg) ? defaultValue : x_luaL_checknumber(arg); }
    lua_Integer x_luaL_checkinteger(int arg) {
        int success = 0;
        lua_Integer result = lua_tointegerx(L, arg, &success);
        if (!success) deferTypeError(arg, "number");
        return result;
    }
    lua_Integer x_luaL_optinteger(int arg, lua_Integer defaultValue) { return lua_isnoneornil(L, arg) ? defaultValue : x_luaL_checkinteger(arg); }
    void x_luaL_checkstack(int size, const char* message) {
        if (!lua_checkstack(L, size)) {
            deferLuaLError(message == NULL ? "stack overflow" : message);
        }
    }
    void x_luaL_checktype(int arg, int type) {
        if (lua_type(L, arg) != type) deferTypeError(arg, lua_typename(L, type));
    }
    void x_luaL_checkany(int arg) {
        if (lua_type(L, arg) == LUA_TNONE) deferArgError(arg, "value expected");
    }
    int x_luaL_newmetatable(const char* typeName)             { return luaL_newmetatable(L, typeName); }
    void x_luaL_setmetatable(const char* typeName)            { luaL_setmetatable(L, typeName); }
    void* x_luaL_testudata(int index, const char* typeName)   { return luaL_testudata(L, index, typeName); }
    void* x_luaL_checkudata(int index, const char* typeName) {
        void* result = luaL_testudata(L, index, typeName);
        if (result == NULL) deferTypeError(index, typeName);
        return result;
    }
    void x_luaL_where(int level)                              { luaL_where(L, level); }
    void x_luaL_error(const char* message)                    { deferLuaLError(message); }
    int x_luaL_fileresult(int status, const char* filename)   { return luaL_fileresult(L, status, filename); }
    int x_luaL_execresult(int status)                         { return luaL_execresult(L, status); }
    int x_luaL_ref(int tableIndex)                            { return luaL_ref(L, tableIndex); }
    void x_luaL_unref(int tableIndex, int reference)          { luaL_unref(L, tableIndex, reference); }
    int x_luaL_loadfilex(const char* filename, const char* mode) { return luaL_loadfilex(L, filename, mode); }
    int x_luaL_loadfile(const char* filename)                 { return luaL_loadfile(L, filename); }
    int x_luaL_loadbufferx(const char* buffer, size_t size, const char* name, const char* mode) { return luaL_loadbufferx(L, buffer, luaBoundedStringLength(buffer, size), name, mode); }
    int x_luaL_loadbuffer(const char* buffer, size_t size, const char* name) { return luaL_loadbuffer(L, buffer, luaBoundedStringLength(buffer, size), name); }
    int x_luaL_loadstring(const char* string)                 { return luaL_loadstring(L, string); }
    static void* x_luaL_alloc(void* userData, void* pointer, size_t oldSize, size_t newSize) { return luaL_alloc(userData, pointer, oldSize, newSize); }
    static LuaState x_luaL_newstate()                         { return LuaState(luaL_newstate()); }
    unsigned x_luaL_makeseed()                               { return luaL_makeseed(L); }
    lua_Integer x_luaL_len(int index)                         { return luaL_len(L, index); }
    std::string x_luaL_gsub(const char* string, const char* pattern, const char* replacement) { return luaCopyString(luaL_gsub(L, string, pattern, replacement)); }
    int x_luaL_getmetafield(int objectIndex, const char* eventName) { return luaL_getmetafield(L, objectIndex, eventName); }
    int x_luaL_getmetatable(const char* typeName)             { return luaL_getmetatable(L, typeName); }
    int x_luaL_getsubtable(int index, const char* fieldName)  { return luaL_getsubtable(L, index, fieldName); }
    void x_luaL_requiref(const char* moduleName, LuaFunctionRegistration* openFunction, int global) {
        // luaL_requiref accepts a bare lua_CFunction, while Java callbacks use
        // a closure whose private first upvalue stores the callback object.
        // Reproduce luaL_requiref's documented stack operations so that the
        // ordinary portable LuaFunction trampoline can be used safely.
        luaL_getsubtable(L, LUA_REGISTRYINDEX, LUA_LOADED_TABLE);
        lua_getfield(L, -1, moduleName);
        if (!lua_toboolean(L, -1)) {
            lua_pop(L, 1);
            x_lua_pushcfunction(openFunction);
            lua_pushstring(L, moduleName);
            lua_call(L, 1, 1);
            lua_pushvalue(L, -1);
            lua_setfield(L, -3, moduleName);
        }
        lua_remove(L, -2);
        if (global) {
            lua_pushvalue(L, -1);
            lua_setglobal(L, moduleName);
        }
    }
    void x_luaL_traceback(LuaState* from, const char* message, int level) { luaL_traceback(L, from == NULL ? L : from->L, message, level); }
    void x_luaL_checkversion()                                { checkVersion = true; }

    // Auxiliary convenience macros that map safely to Java
    void x_luaL_argcheck(int condition, int arg, const char* extraMessage) { if (!condition) deferArgError(arg, extraMessage); }
    void x_luaL_argexpected(int condition, int arg, const char* typeName) { if (!condition) deferTypeError(arg, typeName); }
    std::string x_luaL_checkstring(int arg)                   { const char* value = static_cast<const char*>(x_luaL_checklstring(arg)); return luaCopyString(value, lastStringLength); }
    std::string x_luaL_optstring(int arg, const char* defaultValue) { const char* value = static_cast<const char*>(x_luaL_optlstring(arg, defaultValue)); return luaCopyString(value, lastStringLength); }
    std::string x_luaL_typename(int index)                    { return luaCopyString(luaL_typename(L, index)); }
    int x_luaL_dofile(const char* filename)                   { return luaL_dofile(L, filename); }
    int x_luaL_dostring(const char* string)                   { return luaL_dostring(L, string); }
    void x_luaL_pushfail()                                    { luaL_pushfail(L); }
    void x_luaL_openlibs()                                    { luaL_openlibs(L); }
    void x_luaL_openselectedlibs(int load, int preload)       { luaL_openselectedlibs(L, load, preload); }

    // luaL_Buffer API
    size_t x_luaL_bufflen(LuaBuffer* buffer)                  { return buffer == NULL ? 0 : luaL_bufflen(&buffer->value); }
    void* x_luaL_buffaddr(LuaBuffer* buffer)                  { return buffer == NULL ? NULL : luaL_buffaddr(&buffer->value); }
    void x_luaL_addchar(LuaBuffer* buffer, int value)         { if (buffer != NULL) luaL_addchar(&buffer->value, static_cast<char>(value)); }
    void x_luaL_addsize(LuaBuffer* buffer, size_t size)       { if (buffer != NULL) luaL_addsize(&buffer->value, size); }
    void x_luaL_buffsub(LuaBuffer* buffer, size_t size)       { if (buffer != NULL) luaL_buffsub(&buffer->value, size); }
    void x_luaL_buffinit(LuaBuffer* buffer)                   { if (buffer != NULL) luaL_buffinit(L, &buffer->value); }
    void* x_luaL_prepbuffsize(LuaBuffer* buffer, size_t size) { return buffer == NULL ? NULL : luaL_prepbuffsize(&buffer->value, size); }
    void* x_luaL_prepbuffer(LuaBuffer* buffer)                { return buffer == NULL ? NULL : luaL_prepbuffer(&buffer->value); }
    void x_luaL_addlstring(LuaBuffer* buffer, const char* string, size_t length) { if (buffer != NULL) luaL_addlstring(&buffer->value, string, luaBoundedStringLength(string, length)); }
    void x_luaL_addstring(LuaBuffer* buffer, const char* string) { if (buffer != NULL) luaL_addstring(&buffer->value, string); }
    void x_luaL_addvalue(LuaBuffer* buffer)                   { if (buffer != NULL) luaL_addvalue(&buffer->value); }
    void x_luaL_addgsub(LuaBuffer* buffer, const char* string, const char* pattern, const char* replacement) { if (buffer != NULL) luaL_addgsub(&buffer->value, string, pattern, replacement); }
    void x_luaL_pushresult(LuaBuffer* buffer)                 { if (buffer != NULL) luaL_pushresult(&buffer->value); }
    void x_luaL_pushresultsize(LuaBuffer* buffer, size_t size) { if (buffer != NULL) luaL_pushresultsize(&buffer->value, size); }
    void* x_luaL_buffinitsize(LuaBuffer* buffer, size_t size) { return buffer == NULL ? NULL : luaL_buffinitsize(L, &buffer->value, size); }

    // Standard libraries
    int x_luaopen_base()                                      { return luaopen_base(L); }
    int x_luaopen_package()                                   { return luaopen_package(L); }
    int x_luaopen_coroutine()                                 { return luaopen_coroutine(L); }
    int x_luaopen_debug()                                     { return luaopen_debug(L); }
    int x_luaopen_io()                                        { return luaopen_io(L); }
    int x_luaopen_math()                                      { return luaopen_math(L); }
    int x_luaopen_os()                                        { return luaopen_os(L); }
    int x_luaopen_string()                                    { return luaopen_string(L); }
    int x_luaopen_table()                                     { return luaopen_table(L); }
    int x_luaopen_utf8()                                      { return luaopen_utf8(L); }

    // #### END LOW LEVEL LUA METHODS

    void createContext() {
        if (L != NULL) {
            lua_close(L);
        }
        L = luaL_newstate();
        if (L != NULL) {
            luaL_openlibs(L);
            lua_atpanic(L, &lua_panic);
        }
    }

    void destroyContext()                                    { x_lua_close(); }
    bool isValid() const                                      { return L != NULL; }

    int getLastResumeResults() const                          { return lastResumeResults; }
    int getLastConversionSuccess() const                      { return lastConversionSuccess; }
    lua_Integer getLastIntegerConversion() const              { return lastIntegerConversion; }
    size_t getLastStringLength() const                        { return lastStringLength; }

    std::string dumpStack() {
        if (L == NULL) {
            return std::string();
        }
        std::string stackString;
        int top = lua_gettop(L);
        for (int i = 1; i <= top; i++) {
            int type = lua_type(L, i);
            int negativeIndex = (i - top) - 1;
            std::string position = "[" + std::to_string(i) + "][" + std::to_string(negativeIndex) + "]:";

            if (lua_isboolean(L, i)) {
                stackString.append(position + (lua_toboolean(L, i) ? "true" : "false") + "\n");
            }
            else if (lua_isinteger(L, i)) {
                stackString.append(position + std::to_string(lua_tointeger(L, i)) + "\n");
            }
            else if (lua_isnumber(L, i)) {
                stackString.append(position + std::to_string(lua_tonumber(L, i)) + "\n");
            }
            else if (lua_isstring(L, i)) {
                size_t length = 0;
                const char* value = lua_tolstring(L, i, &length);
                stackString.append(position + luaCopyString(value, length) + "\n");
            }
            else {
                const void* pointer = lua_topointer(L, i);
                auto address = reinterpret_cast<std::uintptr_t>(pointer);
                stackString.append(position + luaCopyString(lua_typename(L, type)) + " Addr: " + std::to_string(address) + "\n");
            }
        }
        return stackString;
    }

    std::string dumpTable() {
        return L == NULL ? std::string() : dumpTableRecursive(std::vector<std::string>(), 0);
    }

    static void setIntToVoid(void* pointer, int value)        { if (pointer != NULL) *static_cast<int*>(pointer) = value; }
    static int getIntFromVoid(void* pointer)                  { return pointer == NULL ? 0 : *static_cast<int*>(pointer); }
    static void setLongToVoid(void* pointer, size_t value)    { if (pointer != NULL) *static_cast<size_t*>(pointer) = value; }
    static size_t getLongFromVoid(void* pointer)              { return pointer == NULL ? 0 : *static_cast<size_t*>(pointer); }
    static void setByteToVoid(void* pointer, size_t offset, int value) { if (pointer != NULL) static_cast<unsigned char*>(pointer)[offset] = static_cast<unsigned char>(value); }
    static int getByteFromVoid(void* pointer, size_t offset)  { return pointer == NULL ? 0 : static_cast<unsigned char*>(pointer)[offset]; }

private:
    int lastResumeResults = 0;
    int lastConversionSuccess = 0;
    lua_Integer lastIntegerConversion = 0;
    size_t lastStringLength = 0;
    std::string lastOptionalString;

    bool hasLuaErrorObject = false;
    bool hasLuaLError = false;
    std::string lastLuaLError;
    bool hasLuaLArgError = false;
    std::string lastLuaLArgError;
    int lastLuaLArg = 0;
    bool hasLuaLTypeError = false;
    std::string lastLuaLTypeName;
    int lastLuaLTypeArg = 0;
    bool checkVersion = false;
    bool hasLuaYield = false;
    int yieldResults = 0;

    void deferLuaLError(const char* message) {
        lastLuaLError = message == NULL ? "" : message;
        hasLuaLError = true;
    }

    void deferArgError(int arg, const char* message) {
        lastLuaLArg = arg;
        lastLuaLArgError = message == NULL ? "" : message;
        hasLuaLArgError = true;
    }

    void deferTypeError(int arg, const char* typeName) {
        lastLuaLTypeArg = arg;
        lastLuaLTypeName = typeName == NULL ? "value" : typeName;
        hasLuaLTypeError = true;
    }

    std::string dumpTableRecursive(std::vector<std::string> visited, int indent) {
        if (lua_istable(L, -1) == 0) {
            return std::string();
        }

        auto tableAddress = reinterpret_cast<std::uintptr_t>(lua_topointer(L, -1));
        visited.push_back(std::to_string(tableAddress));

        std::string tableString;
        std::string prefix = "-";
        for (int i = 0; i < indent; i++) {
            prefix += "--";
        }

        lua_pushnil(L);
        while (lua_next(L, -2) != 0) {
            int keyType = lua_type(L, -2);
            int valueType = lua_type(L, -1);
            std::string keyTypeString = luaCopyString(lua_typename(L, keyType));
            std::string valueTypeString = luaCopyString(lua_typename(L, valueType));
            auto valueAddressNumber = reinterpret_cast<std::uintptr_t>(lua_topointer(L, -1));
            std::string valueAddress = std::to_string(valueAddressNumber);
            std::string keyString;
            std::string valueString;
            std::string keyValueType = "[" + keyTypeString + " = " + valueTypeString + "]";

            if (lua_isinteger(L, -2)) {
                keyString = std::to_string(lua_tointeger(L, -2));
            }
            else if (lua_isnumber(L, -2)) {
                keyString = std::to_string(lua_tonumber(L, -2));
            }
            else if (lua_isstring(L, -2)) {
                size_t length = 0;
                keyString = luaCopyString(lua_tolstring(L, -2, &length), length);
            }
            else {
                keyString = keyTypeString;
            }

            if (lua_isnumber(L, -1)) {
                size_t length = 0;
                valueString = luaCopyString(lua_tolstring(L, -1, &length), length) + " " + keyValueType;
            }
            else if (lua_isstring(L, -1)) {
                size_t length = 0;
                valueString = "'" + luaCopyString(lua_tolstring(L, -1, &length), length) + "' " + keyValueType;
            }
            else {
                visited.push_back(valueAddress);
                valueString = keyValueType + " - Addr: " + valueAddress;
            }

            tableString.append(prefix + " " + keyString + " = " + valueString + "\n");

            if (lua_istable(L, -1)) {
                int occurrences = 0;
                for (const std::string& address : visited) {
                    if (address == valueAddress) {
                        occurrences++;
                    }
                }
                if (occurrences < 2) {
                    tableString += dumpTableRecursive(visited, indent + 1);
                }
            }
            lua_pop(L, 1);
        }
        return tableString;
    }

    friend void validate(lua_State* state, LuaState* lua);
};

static int lua_panic(lua_State* L) {
    size_t length = 0;
    const char* text = lua_tolstring(L, -1, &length);
    std::cout << "PANIC ERROR: " << luaCopyString(text, length) << std::endl;
    return 1;
}

static void validate(lua_State* L, LuaState* lua) {
    // Lua errors and yields use longjmp. Defer them until Java has returned to
    // this native callback boundary so no Java/JNI/FFM frame is unwound.
    if (lua->checkVersion) {
        lua->checkVersion = false;
        luaL_checkversion(L);
    }
    if (lua->hasLuaLTypeError) {
        int arg = lua->lastLuaLTypeArg;
        std::string typeName = lua->lastLuaLTypeName;
        lua->hasLuaLTypeError = false;
        lua->lastLuaLTypeName.clear();
        luaL_typeerror(L, arg, typeName.c_str());
    }
    if (lua->hasLuaLError) {
        std::string error = lua->lastLuaLError;
        lua->hasLuaLError = false;
        lua->lastLuaLError.clear();
        luaL_error(L, "%s", error.c_str());
    }
    if (lua->hasLuaLArgError) {
        int arg = lua->lastLuaLArg;
        std::string error = lua->lastLuaLArgError;
        lua->hasLuaLArgError = false;
        lua->lastLuaLArgError.clear();
        luaL_argerror(L, arg, error.c_str());
    }
    if (lua->hasLuaErrorObject) {
        lua->hasLuaErrorObject = false;
        lua_error(L);
    }
    if (lua->hasLuaYield) {
        int results = lua->yieldResults;
        lua->hasLuaYield = false;
        lua->yieldResults = 0;
        lua_yield(L, results);
    }
}

static int lua_function2(lua_State* L) {
    LuaFunctionRegistration* function = static_cast<LuaFunctionRegistration*>(
            lua_touserdata(L, lua_upvalueindex(1))
    );
    if (function == NULL) {
        return luaL_error(L, "%s", "invalid Java LuaFunction callback");
    }
    // A registered function can run in any coroutine that shares this global
    // state. Give Java a borrowed wrapper for the actual invoking thread.
    LuaState callbackState(L);
    int returnValue = function->onCall(&callbackState);
    validate(L, &callbackState);
    return returnValue;
}
