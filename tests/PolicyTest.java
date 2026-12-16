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
        assert Rules.parse("null").isEmpty();
        assert Rules.encode(Rules.parse("none")).equals("none");
        assert Rules.encode(Rules.parse("wake,com.tencent.mm,wake")).equals("com.tencent.mm,wake");
        assert !Rules.valid("com.test;id");
        try {
            Rules.encode(java.util.Collections.singleton("com.test;id"));
            throw new AssertionError();
        } catch (IllegalArgumentException expected) {}
        Snapshot shot=new Snapshot("CONFIG freeze\nLINK true\nTOKEN yes\nHOOK ready test\nHOOK PowerKeeper installed\n"
                +"G 01-01 01:02:03 received app.test\nG 01-01 01:02:04 broadcast app.test\n"
                +"L 01-01 01:02:03 incoming app.test\nL 01-01 01:02:05 receiver app.test\nEND\n");
        assert shot.events.size()==4 && shot.apps.size()==1;
        assert shot.broadcast==1 && shot.received==1 && shot.network && shot.hooks.size()==1;
        assert shot.events.get(0).stage.equals("receiver") && shot.off.contains("freeze");
        try {new Snapshot("LINK true");throw new AssertionError();}
        catch(IllegalArgumentException expected) {}
        System.out.println("Policy, controls and snapshot checks passed");
    }
}
