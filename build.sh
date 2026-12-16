#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Path to Android 35 android.jar}"
: "${XPOSED_JAR:?Path to Xposed api-82.jar}"
: "${BUILD_TOOLS:?Path to Android build-tools 35.0.0}"
export PATH="$BUILD_TOOLS:$PATH"
cp="$ANDROID_JAR:$XPOSED_JAR"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir -p out "$out/classes" "$out/tests"
javac --release 8 -cp "$cp" -d "$out/classes" src/*.java
javac --release 8 -cp "$cp:$out/classes" -d "$out/tests" tests/*.java
java -ea -cp "$cp:$out/classes:$out/tests" io.github.seitomoyi.hyperpush.PolicyTest "$@"
jar cf "$out/code.jar" -C "$out/classes" .
d8 --min-api 34 --lib "$ANDROID_JAR" --classpath "$XPOSED_JAR" --output "$out" "$out/code.jar"
aapt2 compile --dir res -o "$out/res.zip"
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A assets -o "$out/app.apk" "$out/res.zip"
jar uf "$out/app.apk" -C "$out" classes.dex
zipalign -f -P 16 4 "$out/app.apk" "$out/aligned.apk"
umask 077
keys="${HYPERPUSH_KEYS:-$HOME/.local/share/hyperpush-signing}"
mkdir -p "$keys"
if [[ ! -e "$keys/key.p12" && ! -e "$keys/key.pass" ]]; then
    openssl rand -hex 32 > "$keys/key.pass"
    keytool -genkeypair -alias hyperpush -keyalg RSA -keysize 3072 -validity 10000 -keystore "$keys/key.p12" -storepass:file "$keys/key.pass" -dname "CN=HyperPush"
fi
apk=out/HyperPush-0.2.0.apk
apksigner sign --ks "$keys/key.p12" --ks-pass file:"$keys/key.pass" --out "$apk" "$out/aligned.apk"
apksigner verify --verbose --print-certs "$apk"
zipalign -c -P 16 4 "$apk"
sha256sum "$apk"
