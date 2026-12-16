package io.github.seitomoyi.hyperpush;

public class PolicyTest {
    public static void main(String[] args) throws Exception {
        String action=Policy.RECEIVE, pkg="com.example.chat";
        assert Policy.eligible(action,pkg,10221,10221);
        assert !Policy.eligible(action,null,10221,10221);
        assert !Policy.eligible(action,pkg,10222,10221);
        assert !Policy.eligible(action,pkg,1000,1000);
        assert !Policy.eligible(action,pkg,110221,110221);
        assert !Policy.eligible("android.intent.action.BOOT_COMPLETED",pkg,10221,10221);
        assert Policy.flags(0x10000010)==0x10000020;
        assert Policy.flags(0x20)==0x20;
        Object[] off={false},on={true};
        assert Network.adjust(off) && Boolean.TRUE.equals(off[0]);
        assert !Network.adjust(on) && !Network.adjust(new Object[]{"false"});
        assert !Network.matches("AndroidManifest.xml");
        if(args.length>0) assert Network.matches(args[0]);
        System.out.println("Policy checks passed");
    }
}
