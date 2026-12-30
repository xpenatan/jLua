# Compile upstream Lua as C, keeping the C++ binding translation unit separate.
file(GLOB lua_sources CONFIGURE_DEPENDS "${LUA_SOURCE}/*.c")
list(REMOVE_ITEM lua_sources "${LUA_SOURCE}/lua.c" "${LUA_SOURCE}/ltests.c" "${LUA_SOURCE}/onelua.c")
add_library(lua_impl OBJECT ${lua_sources} LuaCustom.cpp)
target_include_directories(lua_impl PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}" "${LUA_SOURCE}")
target_compile_features(lua_impl PRIVATE c_std_17)
if(MSVC)
    target_compile_definitions(lua_impl PUBLIC NOMINMAX)
    target_compile_options(lua_impl PUBLIC "$<$<COMPILE_LANGUAGE:CXX>:/EHsc>")
elseif(EMSCRIPTEN)
    # Avoid the Windows command line length limit for the exported Lua methods.
    file(WRITE "${CMAKE_CURRENT_BINARY_DIR}/exports.json" "${JP_WEB_EXPORTS}")
    target_link_options(lua_impl INTERFACE "-sEXPORTED_FUNCTIONS=@${CMAKE_CURRENT_BINARY_DIR}/exports.json")
endif()
