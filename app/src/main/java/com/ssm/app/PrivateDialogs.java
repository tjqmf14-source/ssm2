package com.ssm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.view.WindowManager;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Dialogs have their own windows, so privacy must cover them explicitly. */
final class PrivateDialogs {
    private final Activity activity;
    private final Set<Dialog> open = Collections.newSetFromMap(new IdentityHashMap<>());

    PrivateDialogs(Activity activity) { this.activity = activity; }

    AlertDialog.Builder builder() {
        return new AlertDialog.Builder(activity) {
            @Override public AlertDialog create() {
                AlertDialog dialog = super.create();
                return track(dialog);
            }
        };
    }

    <T extends Dialog> T track(T dialog) {
        open.add(dialog);
        dialog.setOnDismissListener(d -> open.remove(dialog));
        if (activity.getSharedPreferences("visual_preferences", Activity.MODE_PRIVATE)
                .getBoolean("app_lock", false) && dialog.getWindow() != null) {
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        return dialog;
    }

    void dismissAll() {
        for (Dialog dialog : open.toArray(new Dialog[0])) dialog.cancel();
        open.clear();
    }

    boolean hasOpenDialogs() {
        for (Dialog dialog : open) if (dialog.isShowing()) return true;
        return false;
    }
}
