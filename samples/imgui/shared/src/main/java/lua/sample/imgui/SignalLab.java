package lua.sample.imgui;

import imgui.ImGuiLoader;
import imgui.ImGuiString;
import imgui.ImGuiStyle;
import imgui.ImVec2;
import imgui.enums.ImGuiCol;
import imgui.enums.ImGuiMouseButton;
import imgui.enums.ImGuiWindowFlags;
import lua.LuaLoader;

import static imgui.ImGuiLoader.imGui;
import static imgui.ImGuiLoader.temp;

public final class SignalLab {
    private static final String HARMONICS = """
            local a = math.sin(x + t)
            local b = math.sin(3 * x - t)
            return 0.7 * a + 0.3 * b""";
    private static final String PULSE = "return math.sin(x - t) >= 0 and 0.85 or -0.85";
    private static final String BEATS = "return math.sin(4 * x + t) * math.cos(x - t / 2)";

    private final ImGuiString code = new ImGuiString(2048);
    private final boolean[] open = {true};
    private final float[] cycles = {3};
    private final float[] speed = {1};
    private final int exitAfterFrames = Integer.parseInt(System.getProperty("jlua.sample.exitAfterFrames", "0"));
    private final float scale;
    private final Keyboard keyboard;
    private boolean keyboardVisible;
    private volatile boolean loaded;
    private volatile Throwable failure;
    private LuaSignal signal;
    private boolean paused;
    private boolean edited;
    private double time;
    private int frames;

    public interface Keyboard {
        void update(boolean editing);
    }

    public SignalLab() {
        this(1, null);
    }

    public SignalLab(float scale, Keyboard keyboard) {
        this.scale = scale;
        this.keyboard = keyboard;
    }

    public void load() {
        LuaLoader.init((success, error) -> {
            if(!success) {
                failure = new IllegalStateException("Could not load Lua", error);
                return;
            }
            ImGuiLoader.init((ready, cause) -> {
                if(!ready) {
                    failure = new IllegalStateException("Could not load ImGui", cause);
                    return;
                }
                loaded = true;
            });
        });
    }

    public boolean isLoaded() {
        if(failure != null) throw new IllegalStateException(failure);
        return loaded;
    }

    /** Run after the backend has created its ImGui context on the graphics thread. */
    public void create() {
        signal = new LuaSignal();
        preset(HARMONICS);
        ImGuiStyle style = imGui().GetStyle();
        style.setWindowPadding(temp().ImVec2_1(20, 16));
        style.setItemSpacing(temp().ImVec2_1(10, 9));
        style.setFramePadding(temp().ImVec2_1(12, 7));
        style.setFrameRounding(4);
        style.setGrabRounding(3);
        style.setWindowBorderSize(0);
        style.ScaleAllSizes(scale);
        style.setFontScaleMain(scale);
        style.setColors(ImGuiCol.WindowBg.getValue(), temp().ImVec4_1(0.055f, 0.075f, 0.11f, 1));
        style.setColors(ImGuiCol.FrameBg.getValue(), temp().ImVec4_1(0.10f, 0.15f, 0.21f, 1));
        style.setColors(ImGuiCol.Button.getValue(), temp().ImVec4_1(0.13f, 0.23f, 0.31f, 1));
        style.setColors(ImGuiCol.PlotLines.getValue(), temp().ImVec4_1(0.25f, 0.94f, 0.77f, 1));
        style.setColors(ImGuiCol.SliderGrab.getValue(), temp().ImVec4_1(0.25f, 0.94f, 0.77f, 1));
    }

    public boolean wantsTextInput() {
        return signal != null && imGui().GetIO().getWantTextInput();
    }

    public void draw(String backend) {
        ImVec2 display = imGui().GetIO().getDisplaySize();
        imGui().SetNextWindowPos(temp().ImVec2_1(0, 0));
        imGui().SetNextWindowSize(display);
        if(imGui().Begin("Signal Lab", open, ImGuiWindowFlags.NoTitleBar
                .or(ImGuiWindowFlags.NoMove).or(ImGuiWindowFlags.NoResize).or(ImGuiWindowFlags.NoSavedSettings))) {
            if(!keyboardVisible) drawPlot(backend, display);
            drawEditor();
        }
        imGui().End();
    }

    private void drawPlot(String backend, ImVec2 display) {
        imGui().AlignTextToFramePadding();
        imGui().TextColored(temp().ImVec4_1(0.25f, 0.94f, 0.77f, 1), "jLua  /  SIGNAL LAB");
        imGui().SameLine();
        imGui().TextDisabled(backend + "  +  Dear ImGui");
        if(!paused) time += imGui().GetIO().getDeltaTime() * speed[0];
        signal.sample(time, cycles[0]);
        if(frames == 0) {
            if(signal.error() != null) throw new IllegalStateException(signal.error());
            System.out.println("jLua ImGui initialized on " + backend);
        }
        float height = Math.max(75 * scale, display.getY() - 306 * scale);
        imGui().PlotLines("##wave", signal.values, signal.values.length, 0, "", -1.1f, 1.1f,
                temp().ImVec2_1(-1, height));
        if(imGui().Button(paused ? "Play" : "Pause")) paused = !paused;
        imGui().SameLine();
        float width = Math.max(70 * scale, (display.getX() - 250 * scale) * 0.5f);
        imGui().SetNextItemWidth(width);
        imGui().SliderFloat("Cycles", cycles, 1, 8, "%.1f");
        imGui().SameLine();
        imGui().SetNextItemWidth(width);
        imGui().SliderFloat("Speed", speed, 0.1f, 4, "%.1fx");
        imGui().SeparatorText("Lua   /   wave(x, t)");
    }

    private void drawEditor() {
        if(imGui().InputTextMultiline("##script", code.bytes(), code.getSize(), temp().ImVec2_1(-1, 82 * scale))) {
            edited = true;
        }
        if(keyboard != null) {
            // Keep the buttons in place until ImGui handles the touch release.
            if(!imGui().IsMouseDown(ImGuiMouseButton.Left)) keyboardVisible = imGui().IsItemActive();
            keyboard.update(keyboardVisible);
        }
        imGui().PushStyleColor(ImGuiCol.Button, temp().ImVec4_1(0.02f, 0.45f, 0.38f, 1));
        if(imGui().Button("Run Lua")) {
            signal.compile(code.getValue());
            edited = false;
        }
        imGui().PopStyleColor();
        imGui().SameLine();
        if(imGui().Button("Harmonics")) preset(HARMONICS);
        imGui().SameLine();
        if(imGui().Button("Beats")) preset(BEATS);
        imGui().SameLine();
        if(imGui().Button("Pulse")) preset(PULSE);
        if(signal.error() != null) {
            imGui().PushStyleColor(ImGuiCol.Text, temp().ImVec4_1(1, 0.55f, 0.46f, 1));
            imGui().PushTextWrapPos();
            imGui().TextUnformatted(signal.error());
            imGui().PopTextWrapPos();
            imGui().PopStyleColor();
        }
        else {
            imGui().TextDisabled(edited ? "Run Lua to apply your edits." :
                    "x is the phase in radians.  t is elapsed time.  Return a value from -1 to 1.");
        }
    }

    public boolean finished() {
        if(++frames != exitAfterFrames) return false;
        System.out.println("jLua ImGui completed " + frames + " frames");
        return true;
    }

    private void preset(String script) {
        code.setValue(script);
        signal.compile(script);
        edited = false;
        time = 0;
    }

    public void dispose() {
        if(keyboard != null) keyboard.update(false);
        if(signal != null) {
            signal.dispose();
            signal = null;
        }
    }
}
