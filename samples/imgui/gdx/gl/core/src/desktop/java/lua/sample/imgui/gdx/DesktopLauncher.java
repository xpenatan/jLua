package lua.sample.imgui.gdx;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

public final class DesktopLauncher {
    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("jLua Signal Lab - libGDX");
        config.setWindowedMode(900, 600);
        config.useVsync(true);
        config.setForegroundFPS(60);

        new Lwjgl3Application(new LuaGdxImGui(), config);
    }
}
