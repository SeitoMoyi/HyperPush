package io.github.seitomoyi.hyperpush;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.*;
import java.io.*;
import java.util.concurrent.*;

public final class Home extends Activity {
    private static final int INK=0xff113938, MUTE=0xff456764, GREEN=0xff92f3c6;
    private LinearLayout column;
    private TextView report;
    private Button scan, repair;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    <T extends View> T add(T v,int gap) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(gap); column.addView(v,lp); return v;
    }
    TextView text(String s,int size,int color,int gap) {
        TextView v=new TextView(this);
        v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setLineSpacing(dp(3),1);return add(v,gap);
    }
    Button button(String s,int color,int ink) {
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(ink);
        b.setBackground(bg(color,16));b.setMinHeight(dp(54));b.setElevation(0);
        return add(b,14);
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView root=new ScrollView(this);
        root.setBackgroundColor(0xfff0f6f3);
        column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(22),dp(56),dp(22),dp(60));
        root.addView(column);setContentView(root);
        text("HYPEROS 4     /     0.1.0",12,MUTE,4).setLetterSpacing(.14f);
        text("HyperPush",36,INK,5).setTypeface(Typeface.DEFAULT_BOLD);
        text("Enable System Framework and PowerKeeper in LSPosed, then reboot. Run one FCM module at a time.",15,MUTE,8);
        scan=button("Read diagnostics with root",INK,GREEN);
        report=text("No scan yet\n\nChecks the Google push connection, WeChat registration cache and recent module events. Message contents and tokens stay out of this report.",14,0xffe4fff2,16);
        report.setTypeface(Typeface.MONOSPACE);report.setBackground(bg(INK,20));
        report.setPadding(dp(18),dp(20),dp(18),dp(20));report.setTextIsSelectable(true);
        text("A broadcast step confirms routing only. Check the receiving phone for the notification.",14,MUTE,12);
        text("WeChat recovery",21,INK,28).setTypeface(Typeface.DEFAULT_BOLD);
        text("Use only for missing registration. First make sure Google registration services are reachable. This action stops WeChat and may invalidate its push ID.",15,MUTE,6);
        repair=button("Review identity refresh",0xffd5ebe2,INK);
        scan.setOnClickListener(v->run(false));
        repair.setOnClickListener(v->new AlertDialog.Builder(this)
            .setTitle("Refresh WeChat’s Firebase ID?")
            .setMessage("This uses root to move three legacy Firebase files into a private backup on the phone and reopen WeChat. Chats are left alone. Delivery could stop until registration succeeds. Backup files remain until removed manually.")
            .setNegativeButton("Cancel",null).setPositiveButton("Back up and refresh",(d,w)->run(true)).show());
    }
    void run(boolean change) {
        scan.setEnabled(false);repair.setEnabled(false);report.setText("Waiting for root access…");
        worker.execute(()->{
            StringBuilder output=new StringBuilder();
            try (InputStream script=getAssets().open(change?"refresh.sh":"status.sh")) {
                Process p=new ProcessBuilder("su","-c","/system/bin/sh").redirectErrorStream(true).start();
                try(OutputStream sink=p.getOutputStream()){byte[] block=new byte[4096]; for(int n;(n=script.read(block))>0;)sink.write(block,0,n);}
                if(!p.waitFor(50,TimeUnit.SECONDS)) {
                    p.destroy();output.append("Timed out. Check current state before retrying.");
                } else {
                    try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                        for(String line;(line=in.readLine())!=null && output.length()<6000;) output.append(line).append('\n');
                    }
                    if(p.exitValue()!=0) output.append("Action incomplete. Check root access and the details above.");
                }
            } catch(Exception e){output.append("Root action unavailable. ").append(e.getClass().getSimpleName());}
            runOnUiThread(()->{
                if(isDestroyed())return;
                report.setText(output.toString().trim());scan.setEnabled(true);repair.setEnabled(true);
            });
        });
    }
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
