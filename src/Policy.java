package io.github.seitomoyi.hyperpush;

final class Policy {
    static final String GMS = "com.google.android.gms";
    static final String RECEIVE = "com.google.android.c2dm.intent.RECEIVE";
    static final String PK = "com.miui.powerkeeper";
    static boolean eligible(String action, String target, int caller, int googleUid) {
        return RECEIVE.equals(action) && target != null && !target.isEmpty()
            && caller >= 10000 && caller < 100000 && caller == googleUid;
    }
    static int flags(int old) {
        // Include stopped packages (0x20), remove exclude-stopped (0x10).
        return (old & ~0x10) | 0x20;
    }
}
