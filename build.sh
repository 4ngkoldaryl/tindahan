#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${TOOLS:?Android build-tools 36.0.0}" "${SDK_JAR:?android.jar API 36}" "${KEY_FILE:?Keystore}" "${PASS_FILE:?Password file}"
mkdir -p build
out=$(mktemp -d "$PWD/build/run.XXXXXX")
mkdir -p "$out"/{classes,gen,dex}
kind=Tindahan
source_dir=src
libs=(lib/core.jar)
if [ "${1:-}" = qa ];then kind=Harness;source_dir=qa;libs=();fi
"$TOOLS/aapt2" compile --dir res -o "$out/res.zip"
cp "$source_dir/AndroidManifest.xml" "$out/AndroidManifest.xml"
"$TOOLS/aapt2" link -o "$out/app.apk" -I "$SDK_JAR" --manifest "$out/AndroidManifest.xml" --java "$out/gen" --min-sdk-version 26 --target-sdk-version 35 --version-code 14 --version-name 1.3.1 "$out/res.zip"
find "$source_dir" "$out/gen" -name '*.java' >"$out/sources"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -bootclasspath "$TOOLS/core-lambda-stubs.jar:$SDK_JAR" -cp lib/core.jar -d "$out/classes" @"$out/sources"
"$TOOLS/d8" --min-api 26 --lib "$SDK_JAR" --output "$out/dex" $(find "$out/classes" -name '*.class') "${libs[@]}"
(cd "$out/dex" && zip -q -0 "$out/app.apk" classes*.dex)
"$TOOLS/zipalign" -f 4 "$out/app.apk" "$out/aligned.apk"
"$TOOLS/apksigner" sign --ks "$KEY_FILE" --ks-pass file:"$PASS_FILE" --out "build/$kind.apk" "$out/aligned.apk"
"$TOOLS/apksigner" verify --verbose "build/$kind.apk"
