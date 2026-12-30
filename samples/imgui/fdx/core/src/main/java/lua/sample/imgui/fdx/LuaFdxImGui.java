package lua.sample.imgui.fdx;

import imgui.fdx.FdxImGui;
import io.github.libfdx.Fdx;
import io.github.libfdx.application.ApplicationAdapter;
import lua.sample.imgui.SignalLab;

public final class LuaFdxImGui extends ApplicationAdapter {
    private final SignalLab lab;
    private Fdx fdx;
    private FdxImGui backend;

    public LuaFdxImGui() {
        this(new SignalLab());
    }

    public LuaFdxImGui(SignalLab lab) {
        this.lab = lab;
    }

    @Override
    public void create(Fdx fdx) {
        this.fdx = fdx;
        lab.load();
    }

    @Override
    public void render() {
        fdx.graphics().main().clear(0.055f, 0.075f, 0.11f, 1);
        if(!lab.isLoaded()) return;
        if(backend == null) {
            backend = FdxImGui.create(fdx);
            lab.create();
        }
        backend.beginFrame();
        lab.draw("libFDX");
        backend.render();
        if(lab.finished()) fdx.app().requestExit();
    }

    @Override
    public void dispose() {
        lab.dispose();
        if(backend != null) backend.dispose();
    }
}
