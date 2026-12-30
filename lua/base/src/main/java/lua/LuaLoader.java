package lua;

import com.github.xpenatan.jparser.loader.JParserLibraryLoader;

public final class LuaLoader {
    private LuaLoader() {}

    public interface OnLoad {
        void onLoad(boolean success, Throwable failure);
    }

    public static void init(OnLoad listener) {
        JParserLibraryLoader.loadAsync("lua", () -> listener.onLoad(true, null),
                failure -> listener.onLoad(false, failure));
    }
}
