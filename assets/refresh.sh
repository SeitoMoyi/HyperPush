set -eu
umask 077
[ "$(id -u)" = 0 ] || exit 1
[ "$(am get-current-user)" = 0 ] || { echo "Switch to the primary profile."; exit 1; }
pm path com.tencent.mm | grep -q '^package:' || { echo "WeChat missing"; exit 1; }
base=/data/user/0/com.tencent.mm
cd "$base"
set -- shared_prefs/com.google.android.gms.appid.xml no_backup/com.google.InstanceId.properties no_backup/com.google.android.gms.appid-no-backup
for f in shared_prefs no_backup "$@"; do
    if [ -L "$f" ]; then echo "Unexpected link. Cancelled."; exit 1; fi
done
for f in "$@"; do
    [ -f "$f" ] || { echo "Unrecognized Firebase layout. Cancelled."; exit 1; }
done
dir=$(mktemp -d /data/local/hyperpush.XXXXXXXX)
echo "Private backup  $dir"
am force-stop --user 0 com.tencent.mm
# A failed copy or comparison leaves every original in place.
for f in "$@"; do
    cp -p "$f" "$dir/"
    cmp "$f" "$dir/${f##*/}"
done
# Roll back if any removal fails before launch.
restore() {
    for f in "$@"; do
        saved="$dir/${f##*/}"
        if [ -f "$saved" ] && [ ! -e "$f" ]; then cp -p "$saved" "$f" && restorecon "$f"; fi
    done
}
trap 'restore "$@"' EXIT
for f in "$@"; do rm "$f"; done
trap - EXIT
echo "Old identity archived. Opening WeChat."
am start -W --user 0 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n com.tencent.mm/.ui.LauncherUI >/dev/null
echo "Keep WeChat open for a minute, then check diagnostics."
