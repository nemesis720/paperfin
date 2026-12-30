package app.paperfin.offline;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;

import static android.content.pm.PackageManager.*;

/** Main-thread only. Never disable an icon while the user is interacting with a screen. */
final class LauncherIcons {
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static int started;
    private static int lastApplied = -1;
    private static Runnable pending;

    static void screenStarted() {
        started++;
        if (pending != null) main.removeCallbacks(pending);
        pending = null;
    }

    static void screenStopped(PaperActivity activity) {
        started--;
        // Do not disturb a draft or switch icons during rotation or navigation.
        if (started != 0 || activity.isChangingConfigurations() ||
                (activity instanceof EditorActivity && !activity.isFinishing())) return;
        Context app = activity.getApplicationContext();
        pending = () -> {
            pending = null;
            if (started != 0) return;
            int desired = app.getSharedPreferences("paperfin", Context.MODE_PRIVATE).getInt("accent", 0);
            if (desired < 0 || desired >= PaperActivity.ACCENTS.length) desired = 0;
            if (desired == lastApplied) return;
            try {
                sync(app, desired);
                lastApplied = desired;
            } catch (RuntimeException unsupported) {
                // OEM policy can reject launcher changes. Keep the in-app accent
                // and retry on the next safe exit without crashing the notebook.
                lastApplied = -1;
            }
        };
        main.postDelayed(pending, 600);
    }

    static ComponentName alias(Context app, int index) {
        String name = index == 0 ? "MainActivity" : "Launcher" + PaperActivity.ACCENTS[index].name;
        return new ComponentName(app, NotesActivity.class.getPackage().getName() + "." + name);
    }

    private static void sync(Context app, int desired) {
        PackageManager pm = app.getPackageManager();
        ArrayList<ComponentName> disable = new ArrayList<>();
        ComponentName enable = null;
        for (int i=0; i<PaperActivity.ACCENTS.length; i++) {
            ComponentName component = alias(app, i);
            int state = pm.getComponentEnabledSetting(component);
            boolean enabled = state == COMPONENT_ENABLED_STATE_DEFAULT ? i==0
                    : state == COMPONENT_ENABLED_STATE_ENABLED;
            if (i == desired && !enabled) enable = component;
            if (i != desired && enabled) disable.add(component);
        }
        if (enable == null && disable.isEmpty()) return;
        if (Build.VERSION.SDK_INT >= 33) {
            Android13.update(pm, enable, disable);
        } else {
            // On older releases keep at least one launchable entry, even on error.
            if (enable != null) pm.setComponentEnabledSetting(enable, COMPONENT_ENABLED_STATE_ENABLED, DONT_KILL_APP);
            for (ComponentName old : disable)
                pm.setComponentEnabledSetting(old, COMPONENT_ENABLED_STATE_DISABLED, DONT_KILL_APP);
        }
    }

    private static final class Android13 {
        static void update(PackageManager pm, ComponentName enable, ArrayList<ComponentName> disable) {
            ArrayList<ComponentEnabledSetting> changes = new ArrayList<>();
            if (enable != null) changes.add(new ComponentEnabledSetting(enable, COMPONENT_ENABLED_STATE_ENABLED, DONT_KILL_APP));
            for (ComponentName old : disable)
                changes.add(new ComponentEnabledSetting(old, COMPONENT_ENABLED_STATE_DISABLED, DONT_KILL_APP));
            pm.setComponentEnabledSettings(changes);
        }
    }
}
