package lua.sample.imgui.fdx;

import io.github.libfdx.application.ApplicationAdapter;
import io.github.libfdx.backend.web.WebApplicationBackend;
import io.github.libfdx.backend.web.WebApplicationConfig;
import io.github.libfdx.graphics.gl.web.WebGLProvider;
import lua.sample.imgui.SignalLab;
import org.teavm.jso.browser.Window;

import static imgui.ImGuiLoader.imGui;

public final class WebLauncher {
    public static void main(String[] args) {
        WebApplicationConfig config = new WebApplicationConfig()
                .title("jLua Signal Lab - libFDX")
                .size(0, 0)
                .canvasId("libfdx-canvas")
                .graphics(new WebGLProvider())
                // Use a plain listener so the web backend skips its default UI Kit loading screen.
                .preloadApplication(new ApplicationAdapter());
        SignalLab lab = new SignalLab();
        new WebApplicationBackend().start(config, new LuaFdxImGui(lab));

        // libFDX consumes mapped keydown events before the browser emits keypress.
        // Send printable keys once and leave shortcuts and navigation to the backend.
        Window.current().onKeyDown(event -> {
            if(lab.wantsTextInput() && !event.isCtrlKey() && !event.isMetaKey()
                    && !event.isAltKey() && !event.isComposing() && event.getKey().length() == 1) {
                event.preventDefault();
                imGui().GetIO().AddInputCharactersUTF8(event.getKey());
            }
        });
    }
}
