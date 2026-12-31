package app.hxreborn.extension.kimi.misc;

import android.app.Activity;
import android.view.View;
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
        PatchSettings.initialize(activity);
        boolean enabled = PatchSettings.keepScreenOn();
        Window window = activity.getWindow();
        if (window != null) {
            if (enabled) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            View decor = window.getDecorView();
            if (decor != null) {
                decor.setKeepScreenOn(enabled);
            }
        }
        View content = activity.findViewById(android.R.id.content);
        if (content != null) {
            content.setKeepScreenOn(enabled);
        }
    }
}
