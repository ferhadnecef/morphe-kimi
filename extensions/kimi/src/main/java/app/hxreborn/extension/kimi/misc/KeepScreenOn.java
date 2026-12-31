package app.hxreborn.extension.kimi.misc;

import android.app.Activity;
import android.view.Window;
import android.view.WindowManager;

import app.hxreborn.extension.kimi.PatchSettings;

public final class KeepScreenOn {

    private KeepScreenOn() {
    }

    public static void apply(Activity activity) {
        if (activity == null) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        if (PatchSettings.keepScreenOn()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }
}
