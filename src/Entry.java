package io.github.seitomoyi.hyperpush;

import android.app.AndroidAppHelper;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Binder;
import android.os.Build;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Entry implements IXposedHookLoadPackage {
    private static final String AM = "com.android.server.am.";
    private static final AtomicBoolean started = new AtomicBoolean();
    private static final AtomicBoolean warned = new AtomicBoolean();

    static void log(String text) { XposedBridge.log("HyperPush | " + text); }

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (Build.VERSION.SDK_INT != 37) return;
        if (Policy.PK.equals(lp.packageName)) {
            Network.install(lp);
            return;
        }
        if (!"android".equals(lp.packageName) || !started.compareAndSet(false,true)) return;
        ClassLoader loader = lp.classLoader;
        // Run before the framework resolves receivers, while Binder still has the sender UID.
        install(loader, AM+"ActivityManagerService", "broadcastIntentWithFeature", 16, 2, Intent.class.getName(), int.class, 0);
        install(loader, AM+"ActivityManagerService", "broadcastIntent", 13, 1, Intent.class.getName(), int.class, 0);
        install(loader, AM+"BroadcastQueueModernStubImpl", "checkApplicationAutoStart", 3, 1, AM+"BroadcastRecord", boolean.class, 1);
        install(loader, AM+"BroadcastQueueModernStubImpl", "checkReceiverIfRestricted", 4, 1, AM+"BroadcastRecord", boolean.class, 2);
        install(loader, "com.miui.server.greeze.AurogonImmobulusMode", "isNoRestrictApp", 1, 0, String.class.getName(), boolean.class, 3);
    }

    private static void install(ClassLoader loader, String owner, String name, int count,
                                int slot, String type, Class<?> result, int kind) {
        try {
            Class<?> cls = Class.forName(owner,false,loader);
            for (Method m : cls.getDeclaredMethods()) {
                Class<?>[] args = m.getParameterTypes();
                if (!name.equals(m.getName()) || args.length != count || m.getReturnType()!=result
                        || !args[slot].getName().equals(type)) continue;
                if (kind==1 && args[2]!=ResolveInfo.class) continue;
                if (kind==2 && (!args[2].getName().equals(AM+"ProcessRecord") || args[3]!=boolean.class)) continue;
                XposedBridge.hookMethod(m,new Gate(slot,kind));
                log("ready " + name);
                return;
            }
            log("missing " + name);
        } catch (Throwable t) { log("skipped " + name + " " + t.getClass().getSimpleName()); }
    }

    private static String target(Intent i) {
        if (i==null || !Policy.RECEIVE.equals(i.getAction())) return null;
        String pkg = i.getPackage();
        if (i.getComponent()==null) return pkg;
        String component = i.getComponent().getPackageName();
        return pkg==null || component.equals(pkg) ? component : null;
    }

    private static boolean verified(Intent i, String pkg, int uid) throws Exception {
        if (pkg==null || uid<10000 || uid>=100000) return false;
        int google = AndroidAppHelper.currentApplication().getPackageManager()
                .getApplicationInfo(Policy.GMS,0).uid;
        return Policy.eligible(i.getAction(),pkg,uid,google);
    }

    private static final class Gate extends XC_MethodHook {
        final int slot,kind;
        Gate(int slot,int kind) { this.slot=slot; this.kind=kind; }
        @Override protected void beforeHookedMethod(MethodHookParam p) {
            try {
                Object arg = p.args[slot];
                if (kind==3) {
                    if (Policy.GMS.equals(arg) && Options.on("freeze")) p.setResult(true);
                    return;
                }
                if (kind==0) {
                    Intent intent = (Intent)arg;
                    String pkg = target(intent);
                    if (pkg==null || !verified(intent,pkg,Binder.getCallingUid())) return;
                    if (!Integer.valueOf(0).equals(p.args[p.args.length-1])) return;
                    if (!Options.wakes(pkg)) return;
                    intent.setFlags(Policy.flags(intent.getFlags()));
                    log("incoming " + pkg);
                    return;
                }
                Intent i = (Intent)XposedHelpers.getObjectField(arg,"intent");
                String pkg = target(i);
                if (pkg==null || !Policy.GMS.equals(XposedHelpers.getObjectField(arg,"callerPackage"))
                    || !verified(i,pkg,XposedHelpers.getIntField(arg,"callingUid"))
                    || XposedHelpers.getIntField(arg,"userId")!=0) return;
                if (!Options.wakes(pkg)) return;
                if (kind==1) {
                    ResolveInfo ri = (ResolveInfo)p.args[2];
                    if (ri==null || ri.activityInfo==null || !pkg.equals(ri.activityInfo.packageName)) return;
                    p.setResult(true);
                    log("autostart allowed " + pkg);
                } else {
                    if (p.args[2]==null) return;
                    android.content.pm.ApplicationInfo info = (android.content.pm.ApplicationInfo)
                        XposedHelpers.getObjectField(p.args[2],"info");
                    if (info==null || !pkg.equals(info.packageName)) return;
                    p.setResult(false);
                    log("receiver allowed " + pkg);
                }
            } catch (Throwable t) {
                if (warned.compareAndSet(false,true)) log("callback skipped " + t.getClass().getSimpleName());
            }
        }
    }
}
