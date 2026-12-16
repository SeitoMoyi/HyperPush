package io.github.seitomoyi.hyperpush;

import java.util.*;

final class Snapshot {
    static final class Event {
        final String date, time, stage, pkg;
        Event(String[] words) {
            date=words[1]; time=words[2]; stage=words[3]; pkg=words[4];
        }
    }
    final List<Event> events=new ArrayList<>();
    final Set<String> hooks=new HashSet<>(), apps=new HashSet<>();
    final List<String> problems=new ArrayList<>();
    Set<String> off=new TreeSet<>();
    String link="", token="";
    boolean network;
    int received,broadcast;
    Snapshot(String raw) {
        boolean end=false, config=false;
        for(String line:raw.split("\n")) {
            String[] a=line.split(" ");
            if(line.equals("END")) end=true;
            if(a.length<2) continue;
            switch(a[0]) {
                case "CONFIG": off=Rules.parse(a[1]); config=true; break;
                case "LINK": link=a[1];break;
                case "TOKEN": token=a[1];break;
                case "HOOK":
                    if(a.length<3) break;
                    if(a[1].equals("ready")) hooks.add(a[2]);
                    else if(line.equals("HOOK PowerKeeper installed")) network=true;
                    else if(!line.contains("first network limit")) problems.add(line.substring(5));
                    break;
                case "L": case "G":
                    if(a.length!=5 || !Rules.valid(a[4]) || !a[3].matches("received|broadcast|incoming|autostart|receiver")) break;
                    Event e=new Event(a); events.add(e); apps.add(e.pkg);
                    if("received".equals(e.stage))received++;
                    if("broadcast".equals(e.stage))broadcast++;
            }
        }
        if(!end || !config)throw new IllegalArgumentException("Incomplete scan");
        Collections.reverse(events);
        String today=new java.text.SimpleDateFormat("MM-dd",Locale.ROOT).format(new Date());
        events.sort((a,b)->order(b,today).compareTo(order(a,today)));
    }
    private String order(Event e,String today) {
        return (e.date.compareTo(today)>0?"0":"1")+e.date+e.time;
    }
}
