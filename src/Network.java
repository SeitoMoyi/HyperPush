package io.github.seitomoyi.hyperpush;

import android.os.Build;
import java.io.FileInputStream;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicBoolean;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

final class Network {
    static final String PACKAGE = "com.miui.powerkeeper";
    private static final String HASH = "26fd64d46f5992642c565da63e6c6616600bd15a517570ed8ecabc1064d63f26";
    private static final String TAG = "HyperPush | PowerKeeper ";
    private static final AtomicBoolean active = new AtomicBoolean();

    static boolean matches(String path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (FileInputStream stream = new FileInputStream(path)) {
            byte[] buffer = new byte[65536];
            for (int n; (n = stream.read(buffer)) > 0;) digest.update(buffer, 0, n);
        }
        byte[] bytes = digest.digest();
        for (int i = 0; i < bytes.length; i++) {
            if ((bytes[i] & 255) != Integer.parseInt(HASH.substring(i*2,i*2+2),16)) return false;
        }
        return true;
    }

    static boolean adjust(Object[] args) {
        if (args == null || args.length != 1 || !Boolean.FALSE.equals(args[0])) return false;
        // This method accepts reachability. PowerKeeper inverts it to obtain the limit.
        args[0] = Boolean.TRUE;
        return true;
    }

    static void install(XC_LoadPackage.LoadPackageParam lp) {
        if (!PACKAGE.equals(lp.packageName) || !PACKAGE.equals(lp.processName)
                || Build.VERSION.SDK_INT != 37 || lp.appInfo == null || active.get()) return;
        try {
            if (!matches(lp.appInfo.sourceDir)) {
                XposedBridge.log(TAG + "unknown PowerKeeper build, skipped");
                return;
            }
            Class<?> observer = Class.forName(PACKAGE+".utils.GmsObserver",false,lp.classLoader);
            Method notify = observer.getDeclaredMethod("notifyFrameworkGmsNetworkChanged",boolean.class);
            Method update = observer.getDeclaredMethod("updateFrameworkGmsNetStatus",boolean.class);
            if (notify.getReturnType()!=void.class || update.getReturnType()!=boolean.class) return;
            if (!active.compareAndSet(false,true)) return;
            // Keep the original callback, status cache, IPC and failure handling intact.
            XposedBridge.hookMethod(notify,new XC_MethodHook() {
                final AtomicBoolean logged = new AtomicBoolean();
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if (Options.on("network") && adjust(param.args) && logged.compareAndSet(false,true))
                        XposedBridge.log(TAG + "first network limit request changed to unrestricted");
                }
            });
            XposedBridge.log(TAG + "installed");
        } catch (Throwable e) {
            XposedBridge.log(TAG + "skipped " + e.getClass().getSimpleName());
        }
    }
}
