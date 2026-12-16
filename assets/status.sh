[ "$(id -u)" = 0 ] || exit 1
echo "CONFIG $(settings get global hyperpush_disabled_v2)"
dumpsys activity service com.google.android.gms/.gcm.GcmService | awk '
/Is client connected:/ {print "LINK", $NF}
/net=.*Received [a-zA-Z0-9_]+\./ {print "G", $1,substr($2,1,8),"received",$5}
/net=.*Successful broadcast to / {print "G", $1,substr($2,1,8),"broadcast",$7}'
file=/data/user/0/com.tencent.mm/shared_prefs/com.google.android.gms.appid.xml
if [ -r "$file" ]; then
    if grep -qF '|T|' "$file"; then echo "TOKEN yes"; else echo "TOKEN no"; fi
fi
grep -hF 'HyperPush | ' /data/adb/lspd/log/modules* 2>/dev/null | awk -F'HyperPush [|] ' '
NF==2 && $2 ~ /^(ready|missing|skipped|PowerKeeper|callback) / {print "HOOK", $2}
NF==2 && $2 ~ /^(incoming|autostart allowed|receiver allowed) / {
    split($2, a, " "); print "L",substr($1,8,5),substr($1,14,8),a[1],a[length(a)]
}' | awk '/^HOOK/ {print;next} {line[n++%160]=$0} END{for(i=(n>160?n-160:0);i<n;i++)print line[i%160]}'
echo END
