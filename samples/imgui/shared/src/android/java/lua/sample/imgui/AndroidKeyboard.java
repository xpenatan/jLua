package lua.sample.imgui;

import android.app.Activity;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import imgui.enums.ImGuiKey;
import java.util.concurrent.ConcurrentLinkedQueue;

import static imgui.ImGuiLoader.imGui;

/** Non-drawing input connection. ImGui owns the text, selection and all visible controls. */
public final class AndroidKeyboard extends View implements SignalLab.Keyboard {
    private final Activity activity;
    private final ConcurrentLinkedQueue<Runnable> input = new ConcurrentLinkedQueue<>();
    private boolean visible;
    private View previousFocus;

    public static SignalLab createLab(Activity activity) {
        String frames = activity.getIntent().getStringExtra("jlua.sample.exitAfterFrames");
        System.setProperty("jlua.sample.exitAfterFrames", frames == null ? "0" : frames);
        return new SignalLab(activity.getResources().getDisplayMetrics().density, new AndroidKeyboard(activity));
    }

    private AndroidKeyboard(Activity activity) {
        super(activity);
        this.activity = activity;
        setFocusableInTouchMode(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    public void update(boolean editing) {
        // Android delivers keyboard events on its UI thread. Only touch ImGui on the render thread.
        for(Runnable event; (event = input.poll()) != null;) {
            if(editing) event.run();
        }
        if(visible == editing) return;
        visible = editing;
        activity.runOnUiThread(() -> {
            InputMethodManager ime = activity.getSystemService(InputMethodManager.class);
            if(editing) {
                previousFocus = activity.getCurrentFocus();
                if(getParent() == null) activity.addContentView(this, new ViewGroup.LayoutParams(1, 1));
                requestFocus();
                ime.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT);
            }
            else {
                ime.hideSoftInputFromWindow(getWindowToken(), 0);
                if(previousFocus != null) previousFocus.requestFocus();
                previousFocus = null;
            }
        });
    }

    @Override
    public boolean onCheckIsTextEditor() {
        return true;
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo info) {
        info.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        info.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN;
        return new BaseInputConnection(this, false) {
            @Override
            public boolean commitText(CharSequence text, int cursor) {
                String value = text.toString();
                input.add(() -> imGui().GetIO().AddInputCharactersUTF8(value));
                return true;
            }

            @Override
            public boolean deleteSurroundingText(int before, int after) {
                for(int i = 0; i < before; i++) press(ImGuiKey.Backspace);
                for(int i = 0; i < after; i++) press(ImGuiKey.Delete);
                return true;
            }
        };
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if(keyCode == KeyEvent.KEYCODE_DEL) press(ImGuiKey.Backspace);
        else if(keyCode == KeyEvent.KEYCODE_ENTER) press(ImGuiKey.Enter);
        else if(event.getUnicodeChar() > 0) {
            int codepoint = event.getUnicodeChar();
            input.add(() -> imGui().GetIO().AddInputCharacter(codepoint));
        }
        else return super.onKeyDown(keyCode, event);
        return true;
    }

    private void press(ImGuiKey key) {
        input.add(() -> {
            imGui().GetIO().AddKeyEvent(key, true);
            imGui().GetIO().AddKeyEvent(key, false);
        });
    }
}
