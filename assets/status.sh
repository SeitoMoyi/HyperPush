[ "$(id -u)" = 0 ] || exit 1
echo "GOOGLE PLAY SERVICES"
dumpsys activity service com.google.android.gms/.gcm.GcmService | awk '
/Is client connected:/ {print "Push connection  " $NF; found=1}
/net=.*Received com.tencent.mm / {last=$1" "$2}
/net=.*Successful broadcast to com.tencent.mm / {ok=$1" "$2}
END {if(!found)print "Connection unknown"; if(last)print "WeChat received  "last; if(ok)print "WeChat broadcast  "ok}'
echo
echo "WECHAT  /  PRIMARY PROFILE"
dumpsys package com.tencent.mm | grep -oE 'versionName=[0-9.]+|stopped=[a-z]+' | head -2
file=/data/user/0/com.tencent.mm/shared_prefs/com.google.android.gms.appid.xml
if [ ! -r "$file" ]; then echo "Identity file unavailable"
elif grep -qF '|T|' "$file"; then echo "Cached Firebase token found"
else echo "No legacy token entry found"; fi
echo
echo "HOOKS  /  CURRENT BOOT LOG"
if ! grep -hF 'HyperPush | ' /data/adb/lspd/log/modules* 2>/dev/null | grep -E 'HyperPush \| (ready|missing|skipped|PowerKeeper|callback)' | cut -c1-250 | sed 's/^.*HyperPush | //' | tail -10 | grep .; then
    echo "No matching LSPosed entries"
fi
echo
echo "RECENT BROADCAST STEPS"
grep -hF 'HyperPush | ' /data/adb/lspd/log/modules* 2>/dev/null | grep -E 'HyperPush \| (incoming|autostart|receiver)' | sed -E 's/^.{13}(.{8}).*HyperPush \| /\1  /' | tail -18
exit 0
