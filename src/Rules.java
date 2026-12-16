package io.github.seitomoyi.hyperpush;

import java.util.*;

final class Rules {
    static final String KEY="hyperpush_disabled_v2";
    static boolean valid(String s) {
        return s!=null && s.length()<230 && s.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+");
    }
    static Set<String> parse(String raw) {
        Set<String> result=new TreeSet<>();
        if(raw!=null) for(String s:raw.split(",")) {
            if(valid(s) || s.matches("wake|freeze|network")) result.add(s);
        }
        return result;
    }
    static String encode(Set<String> keys) {
        String value=String.join(",",new TreeSet<>(keys));
        if(value.length()>3500 || !parse(value).equals(keys)) throw new IllegalArgumentException();
        return value.isEmpty()?"none":value;
    }
}
