package lua.sample.imgui.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.ScreenUtils;
import imgui.gdx.ImGuiGdxGLImpl;
import imgui.gdx.ImGuiGdxInput;
import lua.sample.imgui.SignalLab;

import static imgui.ImGuiLoader.imGui;

public final class LuaGdxImGui extends ApplicationAdapter {
    private final SignalLab lab;
    private ImGuiGdxGLImpl backend;

    public LuaGdxImGui() {
        this(new SignalLab());
    }

    public LuaGdxImGui(SignalLab lab) {
        this.lab = lab;
    }

    @Override
    public void create() {
        lab.load();
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.055f, 0.075f, 0.11f, 1);
        if(!lab.isLoaded()) return;
        if(backend == null) {
            imGui().CreateContext();
            backend = new ImGuiGdxGLImpl(null);
            Gdx.input.setInputProcessor(new ImGuiGdxInput() {
                @Override
                public boolean touchDown(int x, int y, int pointer, int button) {
                    // A touch screen has no preceding mouse-move event.
                    mouseMoved(x, y);
                    return super.touchDown(x, y, pointer, button);
                }
            });
            lab.create();
        }
        backend.newFrame();
        lab.draw("libGDX");
        imGui().Render();
        backend.render(imGui().GetDrawData());
        if(lab.finished()) Gdx.app.exit();
    }

    @Override
    public void dispose() {
        lab.dispose();
        if(backend != null) {
            Gdx.input.setInputProcessor(null);
            backend.dispose();
            imGui().DestroyContext();
        }
    }
}
