package io.github.seitomoyi.hyperpush;

import android.app.AndroidAppHelper;
import android.app.Application;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.*;

final class Options {
    private static volatile Set<String> disabled=Collections.emptySet();
    private static volatile long expires;
    static boolean on(String key) {
        long now=SystemClock.elapsedRealtime();
        if(now>=expires) {
            expires=now+5000;
            try {
                Application app=AndroidAppHelper.currentApplication();
                if(app!=null) disabled=Rules.parse(Settings.Global.getString(app.getContentResolver(),Rules.KEY));
            } catch (RuntimeException | LinkageError ignored) {
                // Preserve last loaded configuration during early boot.
            }
        }
        return !disabled.contains(key);
    }
    static boolean wakes(String target) {return on("wake") && on(target);}
}
