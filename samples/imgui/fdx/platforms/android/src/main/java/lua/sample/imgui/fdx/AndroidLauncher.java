package lua.sample.imgui.fdx;

import io.github.libfdx.application.ApplicationListener;
import io.github.libfdx.backend.android.AndroidApplicationActivity;
import io.github.libfdx.backend.android.AndroidApplicationConfig;
import io.github.libfdx.backend.android.AndroidGlesProvider;
import lua.sample.imgui.AndroidKeyboard;

public final class AndroidLauncher extends AndroidApplicationActivity {
    @Override
    protected AndroidApplicationConfig createApplicationConfig() {
        return new AndroidApplicationConfig()
                .title("jLua Signal Lab - libFDX")
                .size(640, 480)
                .vSync(true)
                .foregroundFps(60)
                .graphics(new AndroidGlesProvider());
    }

    @Override
    protected ApplicationListener createApplicationListener() {
        return new LuaFdxImGui(AndroidKeyboard.createLab(this));
    }
}
