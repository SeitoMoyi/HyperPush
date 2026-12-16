package io.github.seitomoyi.hyperpush;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class Home extends Activity {
    private static final String WX="com.tencent.mm";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Map<String,String> labels=new HashMap<>();
    private final Map<String,Drawable> icons=new HashMap<>();
    private final Set<String> packages=new TreeSet<>();
    private Snapshot data;
    private SharedPreferences prefs;
    private boolean zh,dark,busy;
    private int page,filter,ink,muted,bg,surface,accent,tint,rule;
    private String selected="",scanned="",error="",repairMessage="";
    private LinearLayout frame,body,nav;
    private ScrollView scroll;
    private TextView title;
    private View refresh;
    private String[] tabs;
    private String s(String en,String cn){return zh?cn:en;}
    private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    private GradientDrawable box(int color,int radius){
        GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;
    }
    private LinearLayout group(boolean horizontal){
        LinearLayout v=new LinearLayout(this);v.setOrientation(horizontal?0:1);
        if(horizontal)v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    private void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    private <T extends View>T add(LinearLayout host,T view,int width,int height,float weight,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height,weight);
        lp.topMargin=dp(gap);host.addView(view,lp);return view;
    }
    private TextView label(String value,int size,int color,boolean strong){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create(strong?"sans-serif-medium":"sans-serif",0));
        t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);t.setLineSpacing(dp(2),1);return t;
    }
    private TextView line(LinearLayout parent,String text,int size,int color,int gap){
        return add(parent,label(text,size,color,size>=16),-1,-2,0,gap);
    }
    private LinearLayout card(){
        LinearLayout v=add(body,group(false),-1,-2,0,12);
        v.setBackground(box(surface,24));pad(v,18,17);return v;
    }
    private void section(String text){line(body,text,17,ink,22);}
    private void divider(LinearLayout host){View v=add(host,new View(this),-1,dp(1),0,0);v.setBackgroundColor(rule);}
    private TextView pill(String text,boolean on){
        TextView v=label(text,14,on?accent:muted,true);v.setBackground(box(on?tint:surface,22));
        pad(v,14,10);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(44));return v;
    }
    private void action(LinearLayout host,String text,Runnable fn){
        TextView t=add(host,pill(text,true),-1,-2,0,12);
        t.setOnClickListener(v->{if(!busy)fn.run();});
    }
    private String name(String pkg){
        if(!labels.containsKey(pkg)){
            try{PackageManager pm=getPackageManager();ApplicationInfo a=pm.getApplicationInfo(pkg,0);
                labels.put(pkg,a.loadLabel(pm).toString());icons.put(pkg,a.loadIcon(pm));}
            catch(Exception e){labels.put(pkg,pkg);}
        }
        return labels.get(pkg);
    }
    private void icon(LinearLayout row,String pkg){
        name(pkg);ImageView im=add(row,new ImageView(this),dp(37),dp(37),0,0);
        Drawable d=icons.get(pkg);
        if(d!=null && d.getConstantState()!=null)d=d.getConstantState().newDrawable();
        im.setImageDrawable(d==null?getDrawable(getApplicationInfo().icon):d);
    }
    private void palette(){
        int lang=prefs.getInt("language",0),theme=prefs.getInt("theme",0);
        zh=lang==2 || (lang==0 && Locale.getDefault().getLanguage().equals("zh"));
        dark=theme==2 || (theme==0 && (getResources().getConfiguration().uiMode&48)==32);
        ink=dark?0xfff2f5fa:0xff151a22;muted=dark?0xffacbac9:0xff586576;
        bg=dark?0xff0d1117:0xfff3f5f8;surface=dark?0xff191f27:Color.WHITE;
        accent=dark?0xff80ebc7:0xff006b54;tint=dark?0xff183f39:0xffdcf6ed;
        rule=dark?0xff2e3641:0xffe9edf2;
        tabs=new String[]{s("Overview","概览"),s("Apps","应用"),s("History","记录"),s("Settings","设置")};
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        prefs=getSharedPreferences("display",0);
        if(saved!=null)page=saved.getInt("page");
        packages.add(WX);
        for(ResolveInfo ri:getPackageManager().queryBroadcastReceivers(new Intent(Policy.RECEIVE),PackageManager.MATCH_DISABLED_COMPONENTS))
            if(ri.activityInfo!=null)packages.add(ri.activityInfo.packageName);
        setup();
    }
    private void setup(){
        palette();
        setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setNavigationBarContrastEnforced(false);
        frame=group(false);frame.setBackgroundColor(bg);
        frame.setOnApplyWindowInsetsListener((v,insets)->{
            Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom);return insets;
        });
        LinearLayout head=add(frame,group(true),-1,-2,0,0);pad(head,20,9);
        title=add(head,label("",29,ink,true),0,-2,1,0);
        refresh=add(head,new Glyph(this,4,accent),dp(48),dp(48),0,0);
        refresh.setBackground(box(tint,24));refresh.setContentDescription(s("Refresh with root","使用 Root 刷新"));
        refresh.setOnClickListener(v->scan());
        scroll=add(frame,new ScrollView(this),-1,0,1,0);
        body=group(false);body.setPadding(dp(16),0,dp(16),dp(24));scroll.addView(body);
        nav=add(frame,group(true),-1,-2,0,0);nav.setBackgroundColor(surface);pad(nav,4,7);
        setContentView(frame);
        int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        getWindow().getInsetsController().setSystemBarsAppearance(dark?0:mask,mask);
        paint(false);
    }
    private void paint(boolean keep){
        int y=keep?scroll.getScrollY():0;
        body.removeAllViews();nav.removeAllViews();title.setText(page==0?"HyperPush":tabs[page]);
        refresh.setAlpha(busy?.4f:1f);
        for(int k=0;k<4;k++){
            final int index=k;boolean active=k==page;
            LinearLayout item=add(nav,group(false),0,-2,1,0);item.setGravity(Gravity.CENTER);pad(item,0,6);
            if(active)item.setBackground(box(tint,20));
            int color=active?accent:muted;
            add(item,new Glyph(this,k,color),dp(23),dp(23),0,0);
            add(item,label(tabs[k],12,color,true),-2,-2,0,3);
            item.setSelected(active);item.setOnClickListener(v->{page=index;paint(false);});
        }
        if(busy)line(body,s("Working with root…","正在请求 Root 权限…"),14,accent,10);
        if(!error.isEmpty())line(body,error,14,dark?0xffffafa7:0xffa23a29,10);
        switch(page){case 0:overview();break;case 1:apps();break;case 2:history();break;default:settings();}
        scroll.post(()->scroll.scrollTo(0,y));
    }
    private void pair(LinearLayout host,String key,String value,boolean good){
        LinearLayout row=add(host,group(true),-1,-2,0,0);pad(row,0,10);
        add(row,label(key,15,ink,false),0,-2,1,0);
        add(row,label(value,14,good?accent:muted,true),-2,-2,0,0);
    }
    private void metric(LinearLayout row,String caption,int count){
        LinearLayout col=add(row,group(false),0,-2,1,0);
        line(col,data==null?"—":String.valueOf(count),24,ink,0);
        line(col,caption,12,muted,3);
    }
    private void overview(){
        LinearLayout hero=card();hero.setBackground(box(dark?0xff123c39:0xff093f3c,26));pad(hero,21,20);
        int mint=0xff9af5d1;
        line(hero,s("GOOGLE PLAY SERVICES","谷歌推送服务"),12,mint,0).setLetterSpacing(.09f);
        String state=data==null?s("Ready to check","等待检测"):"true".equals(data.link)?s("Connected","已连接"):"false".equals(data.link)?s("Disconnected","已断开"):s("Unknown","状态未知");
        line(hero,state,29,Color.WHITE,9);
        line(hero,data==null?s("Read local push status and recent activity with root.","使用 Root 读取本机推送状态和近期记录。"):s("Last checked  ","上次检测  ")+scanned,14,0xffc7e7df,6);
        if(data==null)action(hero,s("Check status","检测状态"),this::scan);
        LinearLayout stats=card(),row=add(stats,group(true),-1,-2,0,0);
        metric(row,s("Received","收到推送"),data==null?0:data.received);
        metric(row,s("Broadcast","广播成功"),data==null?0:data.broadcast);
        metric(row,s("Active apps","活跃应用"),data==null?0:data.apps.size());
        line(stats,s("From retained logs. A broadcast does not confirm a visible alert.","基于留存日志。广播成功不代表已显示通知。"),12,muted,13);
        section(s("Module health","模块状态"));
        LinearLayout health=card();
        pair(health,s("Framework hooks","系统框架"),data==null?"—":data.hooks.size()+" / 5",data!=null && data.hooks.size()==5);
        divider(health);
        pair(health,"PowerKeeper",data==null?"—":data.network?s("Loaded","已加载"):s("Unconfirmed","未确认"),data!=null&&data.network);
        divider(health);
        pair(health,s("WeChat token","微信令牌"),data==null?"—":data.token.equals("yes")?s("Cached","已缓存"):s("Unknown","未知"),data!=null&&data.token.equals("yes"));
        if(data!=null){
            section(s("Recent activity","最近活动"));events(3);
        }else line(body,s("In LSPosed, select System Framework and PowerKeeper, then reboot.","请在 LSPosed 勾选系统框架和电量和性能，然后重启。"),14,muted,14);
    }
    private String stage(String value){
        switch(value){
            case "received":return s("Google received","谷歌已收到");
            case "broadcast":return s("Broadcast sent","广播已发送");
            case "autostart":return s("Autostart allowed","允许自启动");
            case "receiver":return s("Receiver allowed","允许接收");
            default:return s("Wake requested","请求唤醒");
        }
    }
    private void choose(String pkg){selected=pkg;page=2;filter=0;paint(false);}
    private void toggle(LinearLayout row,String key){
        Switch sw=add(row,new Switch(this),-2,dp(48),0,0);
        sw.setContentDescription(Rules.valid(key)?name(key):key);
        sw.setEnabled(data!=null && !busy);
        sw.setChecked(data!=null && !data.off.contains(key));
        sw.setFilterTouchesWhenObscured(true);
        sw.setOnCheckedChangeListener((v,on)->{
            if(data==null || busy)return;
            Set<String> next=new TreeSet<>(data.off);
            if(on)next.remove(key);else next.add(key);
            try{
                String raw=Rules.encode(next);
                run("settings put global "+Rules.KEY+" "+raw+" || exit 1\n",false,raw);
            }catch(IllegalArgumentException e){error=s("Too many exclusions.","排除项过多。");paint(true);}
        });
    }
    private boolean stopped(String pkg){
        try {return (getPackageManager().getApplicationInfo(pkg,0).flags & ApplicationInfo.FLAG_STOPPED)!=0;}
        catch(PackageManager.NameNotFoundException e){return false;}
    }
    private void apps(){
        line(body,s("Choose which apps HyperPush can wake. Turning this off leaves Android’s normal notifications intact. Tap an app for history.","选择允许 HyperPush 唤醒的应用。关闭后仍可接收系统正常通知。点按应用查看记录。"),14,muted,6);
        if(data==null)action(body,s("Load controls with root","使用 Root 读取设置"),this::scan);
        else if(data.off.contains("wake"))line(body,s("Wake support is off in Settings.","设置中的唤醒功能已关闭。"),14,accent,12);
        List<String> list=new ArrayList<>(packages);
        list.sort((a,b)->name(a).compareToIgnoreCase(name(b)));
        LinearLayout host=card();
        for(String pkg:list){
            if(host.getChildCount()>0)divider(host);
            LinearLayout row=add(host,group(true),-1,-2,0,0);pad(row,0,10);
            icon(row,pkg);
            LinearLayout words=add(row,group(false),0,-2,1,0);pad(words,10,3);
            line(words,name(pkg),16,ink,0).setMaxLines(2);
            String sub=pkg;
            if(data!=null)for(Snapshot.Event e:data.events)if(pkg.equals(e.pkg)){
                sub=stage(e.stage)+" · "+e.time;break;
            }
            if(stopped(pkg))sub=s("Stopped · ","已停止 · ")+sub;
            line(words,sub,12,muted,4);
            words.setOnClickListener(v->choose(pkg));
            toggle(row,pkg);
        }
    }
    private void history(){
        LinearLayout row=add(body,group(true),-1,-2,0,4);
        String[] names={s("All","全部"),"Google","HyperPush"};
        for(int n=0;n<3;n++){
            final int k=n;TextView t=add(row,pill(names[n],n==filter),0,-2,1,0);
            pad(t,2,8);t.setOnClickListener(v->{filter=k;paint(false);});
        }
        action(body,selected.isEmpty()?s("All apps  ▾","所有应用  ▾"):name(selected)+"  ▾",()->{
            List<String> ids=new ArrayList<>(packages);
            ids.sort((a,b)->name(a).compareToIgnoreCase(name(b)));ids.add(0,"");
            String[] items=new String[ids.size()];items[0]=s("All apps","所有应用");
            for(int n=1;n<items.length;n++)items[n]=name(ids.get(n));
            new AlertDialog.Builder(this).setItems(items,(d,i)->{selected=ids.get(i);paint(false);}).show();
        });
        if(data==null)action(body,s("Read history with root","使用 Root 读取记录"),this::scan);
        else events(200);
    }
    private void events(int limit){
        LinearLayout host=card();int count=0;
        for(Snapshot.Event e:data.events){
            boolean google=e.stage.equals("received")||e.stage.equals("broadcast");
            if(page==2 && ((!selected.isEmpty()&&!selected.equals(e.pkg)) || (filter==1&&!google) || (filter==2&&google)))continue;
            if(count++>0)divider(host);
            LinearLayout row=add(host,group(true),-1,-2,0,0);pad(row,0,10);
            icon(row,e.pkg);
            LinearLayout words=add(row,group(false),0,-2,1,0);pad(words,12,1);
            line(words,name(e.pkg),16,ink,0).setMaxLines(2);line(words,stage(e.stage),13,google?accent:muted,3);
            LinearLayout times=add(row,group(false),-2,-2,0,0);
            line(times,e.time,13,ink,0);line(times,e.date,12,muted,3).setGravity(Gravity.END);
            row.setOnClickListener(v->choose(e.pkg));
            if(count==limit)break;
        }
        if(count==0)line(host,s("No matching events in the current log.","当前日志中没有匹配记录。"),14,muted,0);
    }
    private void setting(LinearLayout host,String name,String detail,String key){
        LinearLayout row=add(host,group(true),-1,-2,0,0);
        LinearLayout col=add(row,group(false),0,-2,1,0);col.setPadding(0,dp(10),dp(12),dp(10));
        line(col,name,16,ink,0);line(col,detail,13,muted,4);toggle(row,key);
    }
    private void choice(LinearLayout host,String label,String key,String[] items){
        int n=prefs.getInt(key,0);
        pair(host,label,items[n]+"   ›",true);
        host.getChildAt(host.getChildCount()-1).setOnClickListener(v->
            new AlertDialog.Builder(this).setTitle(label).setSingleChoiceItems(items,n,(d,i)->{
                prefs.edit().putInt(key,i).apply();d.dismiss();setup();
            }).show());
    }
    private void settings(){
        LinearLayout options=card();
        choice(options,s("Appearance","外观"),"theme",new String[]{s("System","跟随系统"),s("Light","浅色"),s("Dark","深色")});
        divider(options);
        choice(options,s("Language","语言"),"language",new String[]{s("System","跟随系统"),"English","简体中文"});
        section(s("Push controls","推送设置"));
        LinearLayout switches=card();
        setting(switches,s("Wake stopped apps","唤醒已停止应用"),s("Only for targeted Google pushes.","仅处理指定应用的谷歌推送。"),"wake");
        divider(switches);
        setting(switches,s("Freeze protection","防冻结"),s("Keep Google Play services available.","保持谷歌服务可用。"),"freeze");
        divider(switches);
        setting(switches,s("Network protection","网络保护"),s("May increase battery use on poor networks.","网络不佳时可能增加耗电。"),"network");
        if(data==null)action(switches,s("Read controls with root","使用 Root 读取设置"),this::scan);
        line(body,s("Root is needed to save changes. Allow five seconds for the next event. Settings persist after uninstall.","保存需要 Root 权限，约五秒后在下次相关事件中生效。卸载后设置仍会保留。"),13,muted,12);
        if(data!=null && !data.off.isEmpty())action(body,s("Restore all wake and hook defaults","恢复所有唤醒及模块默认设置"),()->
            new AlertDialog.Builder(this).setTitle(s("Enable all hooks and apps?","启用所有功能及应用？"))
                .setNegativeButton(s("Cancel","取消"),null)
                .setPositiveButton(s("Restore","恢复"),(d,w)->run("settings delete global "+Rules.KEY+" >/dev/null || exit 1\n",false,"none")).show());
        section(s("Compatibility","兼容性"));
        LinearLayout checks=card();
        pair(checks,"HyperPush","0.2.0",true);divider(checks);
        pair(checks,"Android API",String.valueOf(Build.VERSION.SDK_INT),Build.VERSION.SDK_INT==37);
        if(data!=null){
            for(String key:new String[]{"broadcastIntent","broadcastIntentWithFeature","checkApplicationAutoStart","checkReceiverIfRestricted","isNoRestrictApp"}){
                boolean ok=data.hooks.contains(key);
                pair(checks,key,ok?"✓":"—",ok);
            }
            pair(checks,"PowerKeeper",data.network?"✓":"—",data.network);
            for(String issue:data.problems)line(checks,issue,13,muted,5);
        }
        section(s("WeChat recovery","微信修复"));
        LinearLayout recovery=card();
        line(recovery,s("Only use this for missing registration. Verify Google connectivity first.","仅在注册失效时使用。请先确认可以连接谷歌注册服务。"),14,muted,0);
        if(!repairMessage.isEmpty())line(recovery,repairMessage,14,accent,8);
        action(recovery,s("Review Firebase reset","查看重置说明"),()->new AlertDialog.Builder(this)
            .setTitle(s("Refresh WeChat’s push ID?","重新注册微信推送？"))
            .setMessage(s("Root will stop WeChat, back up and remove three Firebase files, then reopen WeChat. The old push ID may stop working. Keep WeChat open for a minute. Private backups remain on the phone.","将使用 Root 停止微信，备份并删除三个 Firebase 文件，然后重新打开微信。旧令牌可能失效。请保持微信运行一分钟。私有备份将保留在手机上。"))
            .setNegativeButton(s("Cancel","取消"),null).setPositiveButton(s("Back up and refresh","备份并刷新"),(d,w)->run("",true,null)).show());
    }
    private void scan(){if(!busy)run("",false,null);}
    private void run(String prefix,boolean repair,String expected){
        if(busy)return;
        busy=true;error="";paint(true);
        worker.execute(()->{
            Snapshot next=null;String result="",failure="";
            try(InputStream script=getAssets().open(repair?"refresh.sh":"status.sh")){
                java.lang.Process p=new ProcessBuilder("su","-c","/system/bin/sh").redirectErrorStream(true).start();
                FutureTask<String> reader=new FutureTask<>(()->{
                    StringBuilder out=new StringBuilder();
                    try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()))){
                        for(String x;(x=in.readLine())!=null;)if(out.length()<128000)out.append(x).append('\n');
                    }return out.toString();
                });
                new Thread(reader).start();
                try(OutputStream sink=p.getOutputStream()){
                    sink.write(prefix.getBytes("UTF-8"));byte[] buf=new byte[4096];
                    for(int n;(n=script.read(buf))>0;)sink.write(buf,0,n);
                }
                if(!p.waitFor(50,TimeUnit.SECONDS)){p.destroy();throw new TimeoutException();}
                result=reader.get(3,TimeUnit.SECONDS);
                if(p.exitValue()!=0)throw new IOException();
                if(!repair){
                    next=new Snapshot(result);
                    if(expected!=null && !Rules.encode(next.off).equals(expected))throw new IOException();
                }
            }catch(Exception e){failure=e.getClass().getSimpleName();}
            final Snapshot snapshot=next;final String message=result.trim(),err=failure;
            runOnUiThread(()->{
                if(isDestroyed())return;
                busy=false;
                if(snapshot!=null){
                    data=snapshot;packages.addAll(data.apps);
                    for(String id:data.off)if(Rules.valid(id))packages.add(id);
                    scanned=new java.text.SimpleDateFormat("HH:mm:ss",Locale.ROOT).format(new Date());
                }
                if(repair){
                    repairMessage=message;
                    if(zh)repairMessage=message.replace("Private backup","私有备份")
                        .replace("Old identity archived. Opening WeChat.","已备份原身份，正在打开微信。")
                        .replace("Keep WeChat open for a minute, then check diagnostics.","请保持微信运行一分钟，然后重新检测。")
                        .replace("Switch to the primary profile.","请切换至主用户。")
                        .replace("WeChat missing","未安装微信")
                        .replace("Unexpected link. Cancelled.","发现异常链接，已取消。")
                        .replace("Unrecognized Firebase layout. Cancelled.","无法识别 Firebase 文件结构，已取消。");
                    if(err.isEmpty())data=null;
                }
                if(!err.isEmpty()){
                    error=s("Action incomplete. Check root access. ","操作未完成，请检查 Root 权限。")+err;
                    Toast.makeText(this,error,Toast.LENGTH_LONG).show();
                }
                paint(true);
            });
        });
    }
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putInt("page",page);}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
